package com.esp32controlhub.app

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import kotlinx.coroutines.*
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.util.UUID

class BleManager(private val context: Context) : Esp32Transport {
    companion object {
        val SERVICE: UUID = UUID.fromString("7b4e0001-9c1a-4e83-a801-312a1770aa01")
        val RX: UUID = UUID.fromString("7b4e0002-9c1a-4e83-a801-312a1770aa01")
        val TX: UUID = UUID.fromString("7b4e0003-9c1a-4e83-a801-312a1770aa01")
    }
    private val manager = context.getSystemService(BluetoothManager::class.java)
    private val scanner get() = manager.adapter?.bluetoothLeScanner
    private val found = linkedMapOf<String, BluetoothDevice>()
    private val mutableDevices = MutableStateFlow<List<HubDevice>>(emptyList())
    val devices: StateFlow<List<HubDevice>> = mutableDevices
    private val mutableConnected = MutableStateFlow<String?>(null)
    val connected: StateFlow<String?> = mutableConnected
    private var gatt: BluetoothGatt? = null
    private var rx: BluetoothGattCharacteristic? = null
    private var tx: BluetoothGattCharacteristic? = null
    private var scanCallback: ScanCallback? = null
    private var scanTimeout: Job? = null
    private var connectTimeout: Job? = null
    private var reconnectJob: Job? = null
    private var reconnectTries = 0
    private var intentionalDisconnect = false
    private var pendingCommand: CancellableContinuation<JSONObject>? = null
    private var lastGattMessage: JSONObject? = null

    @SuppressLint("MissingPermission")
    fun scan(): Boolean {
        stopScan(); found.clear(); mutableDevices.value = emptyList()
        if (manager.adapter?.isEnabled != true) return false
        val activeScanner = scanner ?: return false
        val callback = object : ScanCallback() {
            override fun onScanResult(type: Int, result: ScanResult) {
                val device = result.device
                val id = device.address
                found[id] = device
                val label = device.name ?: result.scanRecord?.deviceName ?: "ESP32 $id"
                mutableDevices.value = found.map { (address, item) -> HubDevice(address, if (address == id) label else (item.name ?: "ESP32 $address"), "BLE") }
            }
        }
        scanCallback = callback
        activeScanner.startScan(listOf(ScanFilter.Builder().setServiceUuid(ParcelUuid(SERVICE)).build()), ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), callback)
        scanTimeout = CoroutineScope(Dispatchers.Main).launch { delay(12_000); stopScan() }
        return true
    }

    @SuppressLint("MissingPermission")
    fun stopScan() { scanTimeout?.cancel(); scanCallback?.let { scanner?.stopScan(it) }; scanCallback = null }

    @SuppressLint("MissingPermission")
    fun connect(id: String, onResult: (Boolean, String) -> Unit) {
        val device = found[id] ?: return onResult(false, "Device disappeared")
        gatt?.close(); gatt = null; rx = null; tx = null; intentionalDisconnect=false; connectTimeout?.cancel();reconnectJob?.cancel()
        connectTimeout=CoroutineScope(Dispatchers.Main).launch{delay(10_000);if(mutableConnected.value!=id||rx==null){gatt?.close();gatt=null;onResult(false,"BLE connection timed out")}}
        gatt = device.connectGatt(context, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) { mutableConnected.value = null; connectTimeout?.cancel(); onResult(false, "GATT error $status"); g.close(); if(!intentionalDisconnect) scheduleReconnect(id,onResult); return }
                if (newState == BluetoothProfile.STATE_CONNECTED) { mutableConnected.value = id; g.discoverServices() }
                else { mutableConnected.value = null; connectTimeout?.cancel(); onResult(false, "Disconnected"); if(!intentionalDisconnect) scheduleReconnect(id,onResult) }
            }
            override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
                if (status != BluetoothGatt.GATT_SUCCESS) {connectTimeout?.cancel();return onResult(false, "Service discovery failed")}
                val service = g.getService(SERVICE) ?: run {connectTimeout?.cancel();return onResult(false, "ESP32 service not found")}
                rx = service.getCharacteristic(RX); tx = service.getCharacteristic(TX)
                if (rx == null || tx == null) {connectTimeout?.cancel();return onResult(false, "ESP32 characteristics not found")}
                g.setCharacteristicNotification(tx, true)
                val descriptor = tx?.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
                if (descriptor != null) {
                    if (Build.VERSION.SDK_INT >= 33) g.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    else { @Suppress("DEPRECATION") descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE; @Suppress("DEPRECATION") g.writeDescriptor(descriptor) }
                }
                connectTimeout?.cancel();reconnectTries=0;onResult(true, "BLE connected")
            }
            @Deprecated("Android 13 replaced this callback")
            override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic) { if (characteristic.uuid == TX) deliverMessage(characteristic.value ?: byteArrayOf()) }
            override fun onCharacteristicChanged(g: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) { if (characteristic.uuid == TX) deliverMessage(value) }
        }, BluetoothDevice.TRANSPORT_LE)
    }

    private val mutableMessage = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = mutableMessage

    private fun deliverMessage(value: ByteArray) { val raw=value.toString(Charsets.UTF_8);mutableMessage.value=raw;try{val parsed=JSONObject(raw);lastGattMessage=parsed;pendingCommand?.let{if(it.isActive)it.resume(parsed)};pendingCommand=null}catch(_:Exception){pendingCommand?.let{if(it.isActive)it.resume(JSONObject().put("error","malformed_response"))};pendingCommand=null} }
    override suspend fun health() = JSONObject().put("ok",manager.adapter?.isEnabled==true)
    override suspend fun status(deviceId:String):JSONObject { if(mutableConnected.value!=deviceId)throw IllegalStateException("BLE device is disconnected");return JSONObject().put("online",true).put("deviceId",deviceId).put("lastResponse",lastGattMessage) }
    @SuppressLint("MissingPermission")
    override suspend fun command(deviceId:String,command:JSONObject):JSONObject = withTimeout(6000){suspendCancellableCoroutine{continuation->
        if(mutableConnected.value!=deviceId){continuation.resume(JSONObject().put("success",false).put("error","device_disconnected"));return@suspendCancellableCoroutine}
        val g=gatt;val characteristic=rx;if(g==null||characteristic==null){continuation.resume(JSONObject().put("success",false).put("error","characteristic_unavailable"));return@suspendCancellableCoroutine}
        pendingCommand=continuation
        val bytes=command.toString().toByteArray()
        val ok=if(Build.VERSION.SDK_INT>=33)g.writeCharacteristic(characteristic,bytes,BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)==BluetoothStatusCodes.SUCCESS else { @Suppress("DEPRECATION") characteristic.value=bytes;@Suppress("DEPRECATION") g.writeCharacteristic(characteristic) }
        if(!ok){pendingCommand=null;continuation.resume(JSONObject().put("success",false).put("error","write_failed"))}
        continuation.invokeOnCancellation{pendingCommand=null}
    }}
    private fun scheduleReconnect(id:String,onResult:(Boolean,String)->Unit){if(reconnectTries>=5||reconnectJob?.isActive==true)return;val wait=(1000L shl reconnectTries.coerceAtMost(4));reconnectTries++;reconnectJob=CoroutineScope(Dispatchers.Main).launch{delay(wait);val foundDevice=found[id];if(foundDevice!=null)connect(id,onResult)else{val scanning=scan();if(scanning){delay(5000);stopScan();if(found.containsKey(id))connect(id,onResult)else scheduleReconnect(id,onResult)}}}}

    @SuppressLint("MissingPermission")
    fun command(command: String, value: Boolean, onResult: (Boolean, String) -> Unit) {
        val g = gatt ?: return onResult(false, "Connect over BLE first")
        val characteristic = rx ?: return onResult(false, "BLE command characteristic unavailable")
        val body = JSONObject().put("commandId", UUID.randomUUID().toString()).put("command", command.lowercase()).put("value", value).toString().toByteArray()
        if (Build.VERSION.SDK_INT >= 33) {
            val result = g.writeCharacteristic(characteristic, body, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
            onResult(result == BluetoothStatusCodes.SUCCESS, if (result == BluetoothStatusCodes.SUCCESS) "Command sent" else "BLE write failed: $result")
        } else {
            @Suppress("DEPRECATION") characteristic.value = body
            @Suppress("DEPRECATION") val ok = g.writeCharacteristic(characteristic)
            onResult(ok, if (ok) "Command sent" else "BLE write failed")
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() { intentionalDisconnect=true;reconnectTries=5;reconnectJob?.cancel();connectTimeout?.cancel();stopScan();pendingCommand?.cancel();pendingCommand=null;gatt?.disconnect();gatt?.close();gatt=null;rx=null;tx=null;mutableConnected.value=null }
}
