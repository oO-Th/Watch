package com.othmane.watch

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import java.util.UUID

class WatchConnectionService : Service() {

    companion object {
        const val ACTION_CONNECT = "com.othmane.watch.CONNECT"
        const val ACTION_DISCONNECT = "com.othmane.watch.DISCONNECT"
        const val ACTION_STOP_ALARM = "com.othmane.watch.STOP_ALARM"
        private const val CHANNEL_ID = "othmane_watch_channel"
        private const val NOTIF_ID = 2027

        private val BATTERY_SERVICE_UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
        private val BATTERY_LEVEL_UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")
        private val HEART_RATE_SERVICE_UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        private val HEART_RATE_MEASUREMENT_UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
    }

    private var bluetoothGatt: BluetoothGatt? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var wasEverConnected = false
    private var userRequestedDisconnect = false

    private val antiTheftRunnable = Runnable {
        val st = WatchRepository.state.value
        if (st.antiTheftEnabled && !st.isConnected && !userRequestedDisconnect) {
            AntiTheftAlarm.start(applicationContext)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                mainHandler.removeCallbacks(antiTheftRunnable)
                AntiTheftAlarm.stop(applicationContext)
            }
            ACTION_DISCONNECT -> {
                userRequestedDisconnect = true
                mainHandler.removeCallbacks(antiTheftRunnable)
                AntiTheftAlarm.stop(applicationContext)
                disconnectGatt()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            else -> {
                userRequestedDisconnect = false
                startForeground(NOTIF_ID, buildNotification("جاري الاتصال بالساعة..."))
                connectToWatch(WatchRepository.state.value.watchMac)
            }
        }
        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun connectToWatch(mac: String) {
        try {
            val manager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter: BluetoothAdapter = manager.adapter ?: run {
                WatchRepository.update { it.copy(connectionStatus = "البلوتوث طافي") }
                return
            }
            val device = adapter.getRemoteDevice(mac.trim().uppercase())
            WatchRepository.update { it.copy(connectionStatus = "جاري الاتصال بـ $mac...") }
            bluetoothGatt?.close()
            bluetoothGatt = device.connectGatt(this, true, gattCallback)
        } catch (e: Exception) {
            WatchRepository.update {
                it.copy(isConnected = false, connectionStatus = "خطأ فـ الاتصال: ${e.message}")
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun disconnectGatt() {
        try {
            bluetoothGatt?.disconnect()
            bluetoothGatt?.close()
        } catch (_: Exception) {
        } finally {
            bluetoothGatt = null
            WatchRepository.update {
                it.copy(isConnected = false, connectionStatus = "مقطوع (بإرادتك)")
            }
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                wasEverConnected = true
                mainHandler.removeCallbacks(antiTheftRunnable)
                AntiTheftAlarm.stop(applicationContext)
                WatchRepository.update {
                    it.copy(
                        isConnected = true,
                        watchName = gatt.device.name ?: "Othmane Watch",
                        connectionStatus = "مكونيكطيا"
                    )
                }
                updateNotification("مكونيكطيا مع ساعة عثمان")
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                WatchRepository.update {
                    it.copy(
                        isConnected = false,
                        connectionStatus = "تقطعات الكونيكسيون — كيحاول يرجع..."
                    )
                }
                updateNotification("تقطعات الساعة! كيحاول يعاود يربط...")
                if (wasEverConnected && !userRequestedDisconnect && WatchRepository.state.value.antiTheftEnabled) {
                    mainHandler.removeCallbacks(antiTheftRunnable)
                    mainHandler.postDelayed(antiTheftRunnable, 6000L)
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) return
            val uuids = gatt.services.map { it.uuid.toString().substring(0, 8).uppercase() }
            WatchRepository.update { it.copy(discoveredServices = uuids) }

            val batteryChar = gatt.getService(BATTERY_SERVICE_UUID)?.getCharacteristic(BATTERY_LEVEL_UUID)
            if (batteryChar != null) {
                gatt.readCharacteristic(batteryChar)
            }

            val hrChar = gatt.getService(HEART_RATE_SERVICE_UUID)?.getCharacteristic(HEART_RATE_MEASUREMENT_UUID)
            if (hrChar != null) {
                gatt.setCharacteristicNotification(hrChar, true)
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicRead(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == BATTERY_LEVEL_UUID) {
                val level = characteristic.value?.firstOrNull()?.toInt()?.and(0xFF) ?: -1
                if (level in 0..100) {
                    WatchRepository.update { it.copy(batteryLevel = level) }
                }
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == HEART_RATE_MEASUREMENT_UUID) {
                val data = characteristic.value ?: return
                if (data.size >= 2) {
                    val bpm = data[1].toInt() and 0xFF
                    if (bpm > 0) {
                        WatchRepository.update { it.copy(heartRateBpm = bpm) }
                    }
                }
            }
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Othmane Watch Connection",
            NotificationManager.IMPORTANCE_LOW
        )
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Othmane Watch")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(text: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm.notify(NOTIF_ID, buildNotification(text))
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(antiTheftRunnable)
        AntiTheftAlarm.stop(applicationContext)
        disconnectGatt()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
