package dev.frakw.ftmsbridge.heartrate

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.ParcelUuid
import dev.frakw.ftmsbridge.R
import dev.frakw.ftmsbridge.ftms.CCCD
import dev.frakw.ftmsbridge.ftms.connectLowEnergy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

/** Reads any sensor with the standard Bluetooth Heart Rate Service, such as a chest strap or a sharing fitness tracker. */
@SuppressLint("MissingPermission")
class AndroidHeartRateClient(context: Context) : HeartRateClient {
    private val appContext = context.applicationContext
    private val manager = context.getSystemService(BluetoothManager::class.java)
    private val adapter get() = manager.adapter
    private val mutableState = MutableStateFlow(HeartRateState())
    override val state: StateFlow<HeartRateState> = mutableState.asStateFlow()
    private var gatt: BluetoothGatt? = null

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            add(HeartRateSensor(result.scanRecord?.deviceName ?: result.device.name ?: result.device.address, result.device.address))
        }

        override fun onScanFailed(errorCode: Int) = fail(appContext.getString(R.string.bluetooth_scan_failed, errorCode))
    }

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when {
                !isCurrent(gatt) -> gatt.close()
                status == BluetoothGatt.GATT_SUCCESS && newState == BluetoothProfile.STATE_CONNECTED -> gatt.discoverServices()
                newState == BluetoothProfile.STATE_DISCONNECTED -> fail(appContext.getString(R.string.heart_rate_connection_failed, status))
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (!isCurrent(gatt)) return
            val measurement = gatt.getService(HEART_RATE_SERVICE)?.getCharacteristic(HEART_RATE_MEASUREMENT)
            val descriptor = measurement?.getDescriptor(CCCD)
            if (descriptor == null) return fail(appContext.getString(R.string.heart_rate_not_shared))
            gatt.setCharacteristicNotification(measurement, true)
            val accepted = gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            if (accepted != BluetoothGatt.GATT_SUCCESS) fail(appContext.getString(R.string.heart_rate_connection_failed, accepted))
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            if (!isCurrent(gatt) || descriptor.uuid != CCCD) return
            if (status == BluetoothGatt.GATT_SUCCESS) {
                mutableState.update { it.copy(status = HeartRateStatus.CONNECTED, error = null) }
            } else {
                fail(appContext.getString(R.string.heart_rate_connection_failed, status))
            }
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            if (!isCurrent(gatt) || characteristic.uuid != HEART_RATE_MEASUREMENT) return
            val bpm = HeartRatePacketParser.parse(value)
            mutableState.update { it.copy(bpm = bpm, measuredAtMillis = System.currentTimeMillis()) }
        }
    }

    override fun startScan() {
        release()
        val scanner = adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner ?: return fail(appContext.getString(R.string.bluetooth_off))
        mutableState.value = HeartRateState(status = HeartRateStatus.SCANNING)
        // A tracker that already talks to its own app on this phone may not advertise, so it has to be listed separately.
        manager.getConnectedDevices(BluetoothProfile.GATT)
            .filter { it.bondState == BluetoothDevice.BOND_BONDED }
            .forEach { add(HeartRateSensor(it.name ?: it.address, it.address)) }
        val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(HEART_RATE_SERVICE)).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        scanner.startScan(listOf(filter), settings, scanCallback)
    }

    override fun stopScan() {
        if (mutableState.value.status != HeartRateStatus.SCANNING) return
        adapter?.bluetoothLeScanner?.stopScan(scanCallback)
        mutableState.update { it.copy(status = HeartRateStatus.OFF) }
    }

    override fun connect(address: String) {
        stopScan()
        release()
        val device = adapter?.takeIf { it.isEnabled }?.getRemoteDevice(address) ?: return fail(appContext.getString(R.string.bluetooth_off))
        mutableState.update { it.copy(status = HeartRateStatus.CONNECTING, bpm = null) }
        gatt = device.connectLowEnergy(appContext, callback)
    }

    override fun disconnect() {
        stopScan()
        release()
        mutableState.value = HeartRateState()
    }

    private fun add(sensor: HeartRateSensor) = mutableState.update { state ->
        state.copy(found = state.found.filterNot { it.address == sensor.address } + sensor)
    }

    private fun release() {
        gatt?.disconnect()
        gatt?.close()
        gatt = null
    }

    private fun isCurrent(callbackGatt: BluetoothGatt) = gatt === callbackGatt

    private fun fail(message: String) {
        release()
        mutableState.update { it.copy(status = HeartRateStatus.OFF, bpm = null, error = message) }
    }

    private companion object {
        val HEART_RATE_SERVICE: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HEART_RATE_MEASUREMENT: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    }
}
