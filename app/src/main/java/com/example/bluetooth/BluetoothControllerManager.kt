package com.example.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.model.ConnectionState
import com.example.model.DiagnosticEvent
import com.example.model.DiagnosticsSnapshot
import com.example.model.PairedDeviceInfo
import com.example.protocol.BluePadProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Real Android Bluetooth Classic RFCOMM transport layer for BluePad.
 * Connects ONLY to genuine paired Bluetooth devices running the BluePad Receiver service UUID.
 * Never reports Connected until a real RFCOMM socket is established.
 *
 * All socket writes run on a dedicated background IO coroutine fed by bounded non-blocking
 * queues so the Compose UI thread never blocks on Bluetooth I/O.
 */
class BluetoothControllerManager(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val seqCounter = AtomicInteger(0)
    private val timeFormatter = SimpleDateFormat("HH:mm:ss", Locale.US)

    private val bluetoothAdapter: BluetoothAdapter? by lazy {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        manager?.adapter
    }

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<PairedDeviceInfo>>(emptyList())
    val pairedDevices: StateFlow<List<PairedDeviceInfo>> = _pairedDevices.asStateFlow()

    private val _diagnostics = MutableStateFlow(DiagnosticsSnapshot())
    val diagnostics: StateFlow<DiagnosticsSnapshot> = _diagnostics.asStateFlow()

    @Volatile
    private var activeSocket: BluetoothSocket? = null

    @Volatile
    private var outputStream: OutputStream? = null

    @Volatile
    private var intentionalDisconnect = false

    @Volatile
    private var packetsSentWindow = 0L

    @Volatile
    private var lastRateCheckMs = SystemClock.elapsedRealtime()

    @Volatile
    private var lastPongElapsedMs = 0L

    @Volatile
    private var connectedElapsedMs = 0L

    private val socketClosing = AtomicBoolean(false)
    private val socketLock = Any()
    private val writeLock = Any()

    // Non-blocking outbound frame queues:
    // Control queue (handshake, pong, release_all) always preempts regular input frames.
    private val controlTxChannel = Channel<ByteArray>(capacity = 32, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    private val dataTxChannel = Channel<ByteArray>(capacity = 128, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private var connectionJob: Job? = null
    private var readJob: Job? = null
    private var writeJob: Job? = null
    private var heartbeatJob: Job? = null

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false)

    fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            emptyArray()
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices(): List<PairedDeviceInfo> {
        if (!hasConnectPermission()) {
            logEvent("Missing Bluetooth Connect permission", isError = true)
            _pairedDevices.value = emptyList()
            return emptyList()
        }
        val adapter = bluetoothAdapter
        if (adapter == null) {
            logEvent("Bluetooth hardware unavailable on this device", isError = true)
            _pairedDevices.value = emptyList()
            return emptyList()
        }
        if (!isBluetoothEnabled()) {
            logEvent("Bluetooth is turned off", isError = true)
            _pairedDevices.value = emptyList()
            return emptyList()
        }

        val devices = runCatching {
            adapter.bondedDevices.orEmpty().map { device ->
                val isComputer = device.bluetoothClass?.majorDeviceClass == BluetoothClass.Device.Major.COMPUTER
                PairedDeviceInfo(
                    name = device.name ?: "Unnamed Device",
                    address = device.address,
                    isComputerLike = isComputer
                )
            }.sortedWith(compareByDescending<PairedDeviceInfo> { it.isComputerLike }.thenBy { it.name })
        }.getOrElse { ex ->
            logEvent("Failed to read paired devices: ${ex.message}", isError = true)
            emptyList()
        }

        _pairedDevices.value = devices
        logEvent("Scanned ${devices.size} paired Bluetooth device(s)")
        return devices
    }

    fun connect(address: String, displayName: String, autoReconnect: Boolean = true) {
        if (!hasConnectPermission()) {
            _connectionState.value = ConnectionState.Error("Bluetooth permission required", displayName)
            logEvent("Cannot connect: BLUETOOTH_CONNECT denied", isError = true)
            return
        }
        val adapter = bluetoothAdapter
        if (adapter == null) {
            _connectionState.value = ConnectionState.Error("Bluetooth unavailable", displayName)
            logEvent("Cannot connect: no Bluetooth adapter", isError = true)
            return
        }
        if (!isBluetoothEnabled()) {
            _connectionState.value = ConnectionState.Error("Turn on Bluetooth to connect", displayName)
            logEvent("Cannot connect: Bluetooth adapter disabled", isError = true)
            return
        }

        intentionalDisconnect = false
        connectionJob?.cancel()
        connectionJob = scope.launch {
            closeSocketInternal(sendReleaseFirst = false)
            attemptConnectionLoop(adapter, address, displayName, autoReconnect)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun attemptConnectionLoop(
        adapter: BluetoothAdapter,
        address: String,
        displayName: String,
        autoReconnect: Boolean
    ) {
        val maxAttempts = if (autoReconnect) 3 else 1
        for (attempt in 1..maxAttempts) {
            if (intentionalDisconnect) return

            _connectionState.value = if (attempt == 1) {
                ConnectionState.Connecting(displayName, address)
            } else {
                _diagnostics.update { it.copy(reconnectCount = it.reconnectCount + 1) }
                ConnectionState.Reconnecting(displayName, address, attempt)
            }
            logEvent("Opening RFCOMM link to $displayName (attempt $attempt/$maxAttempts)")

            val socket = openRfcommSocketWithTimeout(adapter, address)
            if (socket != null && socket.isConnected) {
                if (intentionalDisconnect) {
                    runCatching { socket.close() }
                    return
                }
                val now = SystemClock.elapsedRealtime()
                synchronized(socketLock) {
                    socketClosing.set(false)
                    activeSocket = socket
                    outputStream = socket.outputStream
                    connectedElapsedMs = now
                    lastPongElapsedMs = now
                    packetsSentWindow = 0L
                    lastRateCheckMs = now
                }
                drainPendingQueues()
                _connectionState.value = ConnectionState.Connected(
                    deviceName = displayName,
                    address = address,
                    rttMs = null,
                    receiverProtocolVersion = null
                )
                logEvent("RFCOMM socket open — sending BluePad v1 handshake")
                startWriteLoop(socket)
                enqueueControlFrame(
                    BluePadProtocol.encodeHelloHandshake(
                        seq = nextSeq(),
                        deviceName = Build.MODEL ?: "Android"
                    )
                )
                startReadLoop(socket, displayName, address)
                startHeartbeatLoop(socket)
                return
            } else {
                val reason = "No BluePad Receiver listening on $displayName"
                logEvent(reason, isError = true)
                _diagnostics.update { it.copy(lastError = reason) }
                if (attempt < maxAttempts && !intentionalDisconnect) {
                    delay(1800L * attempt)
                } else if (!intentionalDisconnect) {
                    _connectionState.value = ConnectionState.Error(reason, displayName)
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun openRfcommSocketWithTimeout(
        adapter: BluetoothAdapter,
        address: String
    ): BluetoothSocket? = withContext(Dispatchers.IO) {
        withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
            var socket: BluetoothSocket? = null
            try {
                runCatching { adapter.cancelDiscovery() }
                val device: BluetoothDevice = adapter.getRemoteDevice(address)
                socket = device.createRfcommSocketToServiceRecord(BluePadProtocol.SERVICE_UUID)
                socket.connect()
                socket
            } catch (ex: Exception) {
                runCatching { socket?.close() }
                logEvent("RFCOMM connect error: ${ex.message ?: ex.javaClass.simpleName}", isError = true)
                null
            }
        }
    }

    private fun startWriteLoop(socket: BluetoothSocket) {
        writeJob?.cancel()
        writeJob = scope.launch {
            try {
                while (isActive && !intentionalDisconnect && activeSocket === socket) {
                    val frame = controlTxChannel.tryReceive().getOrNull()
                        ?: dataTxChannel.tryReceive().getOrNull()
                        ?: waitForNextFrame()
                    if (frame != null) {
                        writeFrameBlocking(socket, frame)
                    }
                }
            } catch (ex: IOException) {
                if (!intentionalDisconnect) {
                    handleUnexpectedDisconnect("TX failed: ${ex.message ?: "stream error"}")
                }
            }
        }
    }

    private suspend fun waitForNextFrame(): ByteArray? {
        return kotlinx.coroutines.selects.select {
            controlTxChannel.onReceiveCatching { it.getOrNull() }
            dataTxChannel.onReceiveCatching { it.getOrNull() }
        }
    }

    private fun writeFrameBlocking(socket: BluetoothSocket, frame: ByteArray) {
        val out = outputStream ?: return
        if (activeSocket !== socket || socketClosing.get()) return
        synchronized(writeLock) {
            out.write(frame)
            out.flush()
        }
        packetsSentWindow++
        val now = SystemClock.elapsedRealtime()
        val elapsed = now - lastRateCheckMs
        val computedHz = if (elapsed >= 500L) {
            val hz = ((packetsSentWindow * 1000L) / elapsed).toInt()
            packetsSentWindow = 0L
            lastRateCheckMs = now
            hz
        } else null

        _diagnostics.update { snap ->
            snap.copy(
                txPackets = snap.txPackets + 1,
                txRateHz = computedHz ?: snap.txRateHz
            )
        }
    }

    private fun startReadLoop(socket: BluetoothSocket, deviceName: String, address: String) {
        readJob?.cancel()
        readJob = scope.launch {
            val decoder = BluePadProtocol.FrameDecoder()
            val readBuffer = ByteArray(256)
            try {
                val input = socket.inputStream
                while (isActive && activeSocket === socket && socket.isConnected && !intentionalDisconnect) {
                    val bytesRead = input.read(readBuffer)
                    if (bytesRead <= 0) break
                    decoder.feed(readBuffer, bytesRead) { frame ->
                        _diagnostics.update { it.copy(rxPackets = it.rxPackets + 1) }
                        handleIncomingFrame(frame, deviceName, address)
                    }
                }
            } catch (ex: IOException) {
                if (!intentionalDisconnect) {
                    val msg = "Connection lost: ${ex.message ?: "stream closed"}"
                    logEvent(msg, isError = true)
                    _diagnostics.update { it.copy(lastError = msg) }
                }
            } finally {
                if (!intentionalDisconnect && activeSocket === socket) {
                    closeSocketInternal(sendReleaseFirst = false)
                    _connectionState.value = ConnectionState.Disconnected
                }
            }
        }
    }

    private fun handleIncomingFrame(
        frame: BluePadProtocol.DecodedFrame,
        deviceName: String,
        address: String
    ) {
        when (frame.type) {
            BluePadProtocol.TYPE_HEARTBEAT_PONG -> {
                if (frame.payload.size >= 4) {
                    val now = SystemClock.elapsedRealtime()
                    lastPongElapsedMs = now
                    val sentTs = ByteBuffer.wrap(frame.payload).order(ByteOrder.LITTLE_ENDIAN).int.toLong() and 0xFFFFFFFFL
                    val rtt = ((now and 0xFFFFFFFFL) - sentTs).toInt().coerceIn(0, 9999)
                    _diagnostics.update { it.copy(lastRttMs = rtt) }
                    val cur = _connectionState.value
                    if (cur is ConnectionState.Connected) {
                        _connectionState.value = cur.copy(rttMs = rtt)
                    }
                }
            }
            BluePadProtocol.TYPE_HEARTBEAT_PING -> {
                if (frame.payload.size >= 4) {
                    val echoTs = ByteBuffer.wrap(frame.payload).order(ByteOrder.LITTLE_ENDIAN).int
                    enqueueControlFrame(BluePadProtocol.encodeHeartbeatPong(nextSeq(), echoTs))
                }
            }
            BluePadProtocol.TYPE_HELLO_HANDSHAKE -> {
                lastPongElapsedMs = SystemClock.elapsedRealtime()
                val remoteVer = frame.payload.firstOrNull()?.toInt()?.and(0xFF) ?: 1
                _diagnostics.update { it.copy(remoteVersion = remoteVer) }
                _connectionState.value = ConnectionState.Connected(
                    deviceName = deviceName,
                    address = address,
                    rttMs = _diagnostics.value.lastRttMs,
                    receiverProtocolVersion = remoteVer
                )
                logEvent("Receiver handshake OK (protocol v$remoteVer)")
            }
            BluePadProtocol.TYPE_STATUS_ACK -> {
                val status = frame.payload.firstOrNull()?.toInt()?.and(0xFF) ?: 0
                logEvent("Receiver ACK status=$status")
            }
        }
    }

    private fun startHeartbeatLoop(socket: BluetoothSocket) {
        heartbeatJob?.cancel()
        heartbeatJob = scope.launch {
            while (isActive && !intentionalDisconnect && activeSocket === socket && isConnected()) {
                val now = SystemClock.elapsedRealtime()
                val idleSincePong = now - lastPongElapsedMs
                val uptime = now - connectedElapsedMs
                if (uptime > HEARTBEAT_TIMEOUT_MS && idleSincePong > HEARTBEAT_TIMEOUT_MS) {
                    handleUnexpectedDisconnect("Heartbeat timeout (${idleSincePong}ms without pong)")
                    return@launch
                }
                enqueueControlFrame(BluePadProtocol.encodeHeartbeatPing(nextSeq(), now))
                delay(HEARTBEAT_INTERVAL_MS)
            }
        }
    }

    private fun handleUnexpectedDisconnect(reason: String) {
        if (intentionalDisconnect) return
        logEvent(reason, isError = true)
        _diagnostics.update { it.copy(lastError = reason) }
        closeSocketInternal(sendReleaseFirst = false)
        _connectionState.value = ConnectionState.Disconnected
    }

    fun isConnected(): Boolean =
        _connectionState.value is ConnectionState.Connected && activeSocket?.isConnected == true

    /** Non-blocking safety release frame dispatched on the high-priority control queue. */
    fun sendReleaseAll() {
        if (outputStream != null && !socketClosing.get()) {
            enqueueControlFrame(BluePadProtocol.encodeReleaseAll(nextSeq()))
            logEvent("Queued RELEASE_ALL safety frame")
        }
    }

    /** Non-blocking enqueue for input frames; safe to call from the main/UI thread. */
    fun sendFrame(frame: ByteArray): Boolean {
        if (outputStream == null || socketClosing.get()) return false
        return dataTxChannel.trySend(frame).isSuccess
    }

    private fun enqueueControlFrame(frame: ByteArray): Boolean {
        if (outputStream == null || socketClosing.get()) return false
        return controlTxChannel.trySend(frame).isSuccess
    }

    private fun drainPendingQueues() {
        while (controlTxChannel.tryReceive().isSuccess) { /* discard stale */ }
        while (dataTxChannel.tryReceive().isSuccess) { /* discard stale */ }
    }

    fun disconnect() {
        intentionalDisconnect = true
        connectionJob?.cancel()
        heartbeatJob?.cancel()
        readJob?.cancel()
        writeJob?.cancel()
        scope.launch {
            closeSocketInternal(sendReleaseFirst = true)
            _connectionState.value = ConnectionState.Disconnected
            logEvent("Disconnected cleanly")
        }
    }

    private fun closeSocketInternal(sendReleaseFirst: Boolean) {
        if (!socketClosing.compareAndSet(false, true)) return
        val socketToClose: BluetoothSocket?
        val outToFlush: OutputStream?
        synchronized(socketLock) {
            socketToClose = activeSocket
            outToFlush = outputStream
            outputStream = null
            activeSocket = null
        }
        drainPendingQueues()
        if (sendReleaseFirst && outToFlush != null) {
            runCatching {
                synchronized(writeLock) {
                    outToFlush.write(BluePadProtocol.encodeReleaseAll(nextSeq()))
                    outToFlush.flush()
                }
            }
        }
        runCatching { socketToClose?.close() }
        _diagnostics.update { it.copy(txRateHz = 0, lastRttMs = null) }
    }

    fun nextSeq(): Int = seqCounter.getAndIncrement() and 0xFF

    fun clearDiagnosticsLog() {
        _diagnostics.update { it.copy(events = emptyList(), lastError = null) }
    }

    fun logEvent(message: String, isError: Boolean = false) {
        val label = synchronized(timeFormatter) { timeFormatter.format(Date()) }
        val entry = DiagnosticEvent(label, message, isError)
        _diagnostics.update { snap ->
            snap.copy(events = (listOf(entry) + snap.events).take(40))
        }
    }

    fun release() {
        intentionalDisconnect = true
        connectionJob?.cancel()
        heartbeatJob?.cancel()
        readJob?.cancel()
        writeJob?.cancel()
        // Never block caller thread on socket I/O during Activity teardown
        scope.launch {
            closeSocketInternal(sendReleaseFirst = true)
        }
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 8_000L
        private const val HEARTBEAT_INTERVAL_MS = 1_500L
        private const val HEARTBEAT_TIMEOUT_MS = 8_000L
    }
}
