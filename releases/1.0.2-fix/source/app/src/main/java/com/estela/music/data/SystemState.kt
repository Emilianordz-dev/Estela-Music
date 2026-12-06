package com.estela.music.data

import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings

/** Estado y acciones REALES del teléfono para los toggles rápidos. */
object SystemState {
    /** Una salida de audio física o virtual que el teléfono ofrece ahora. */
    data class SalidaAudio(
        val device: AudioDeviceInfo,
        val nombre: String
    ) {
        val key: String
            get() = "${device.type}|${device.address ?: ""}|${device.productName ?: ""}"
    }

    fun salidasAudio(ctx: Context): List<SalidaAudio> = runCatching {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .asSequence()
            .filter { it.isSink }
            .filter { it.type != AudioDeviceInfo.TYPE_TELEPHONY }
            .map { d ->
                SalidaAudio(d, nombreSalida(d))
            }
            .distinctBy { it.key }
            .toList()
    }.getOrDefault(emptyList())

    fun buscarSalida(ctx: Context, key: String): SalidaAudio? {
        if (key.isBlank()) return null
        return salidasAudio(ctx).firstOrNull { it.key == key }
    }

    private fun nombreSalida(d: AudioDeviceInfo): String {
        val producto = d.productName?.toString()?.trim().orEmpty()
        val generico = when (d.type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> "Altavoz del teléfono"
            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE -> "Auricular del teléfono"
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Auriculares con cable"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Auriculares con micrófono"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth (manos libres)"
            AudioDeviceInfo.TYPE_USB_HEADSET -> "Auriculares USB"
            AudioDeviceInfo.TYPE_USB_DEVICE -> "Dispositivo USB"
            AudioDeviceInfo.TYPE_USB_ACCESSORY -> "Accesorio USB"
            AudioDeviceInfo.TYPE_HEARING_AID -> "Audífono"
            AudioDeviceInfo.TYPE_HDMI -> "HDMI"
            AudioDeviceInfo.TYPE_HDMI_ARC -> "HDMI ARC"
            29 -> "HDMI eARC" // TYPE_HDMI_EARC (API 31)
            AudioDeviceInfo.TYPE_DOCK -> "Base"
            AudioDeviceInfo.TYPE_LINE_ANALOG -> "Línea analógica"
            AudioDeviceInfo.TYPE_LINE_DIGITAL -> "Línea digital"
            26, 27, 30 -> "Bluetooth LE" // TYPE_BLE_HEADSET/SPEAKER/BROADCAST
            else -> "Salida de audio"
        }
        return when {
            producto.isBlank() -> generico
            producto.equals(generico, ignoreCase = true) -> generico
            d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                d.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "$producto (Bluetooth)"
            else -> producto
        }
    }
    fun wifiOn(ctx: Context): Boolean = runCatching {
        val cm = ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val red = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(red) ?: return false
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }.getOrDefault(false)

    fun bluetoothOn(ctx: Context): Boolean = runCatching {
        val bm = ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bm.adapter?.isEnabled == true
    }.getOrDefault(false)

    fun dndOn(ctx: Context): Boolean = runCatching {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL
    }.getOrDefault(false)

    fun abrirAjuste(ctx: Context, clave: String) {
        val intent = when (clave) {
            "wifi" -> if (Build.VERSION.SDK_INT >= 29) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "do_not_disturb_on" -> Intent(Settings.ACTION_SOUND_SETTINGS)
            else -> null
        }
        if (intent != null) {
            runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    fun toggleLinterna(ctx: Context, encender: Boolean): Boolean = runCatching {
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull { camId ->
            cm.getCameraCharacteristics(camId)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return false
        cm.setTorchMode(id, encender)
        true
    }.getOrDefault(false)

    }