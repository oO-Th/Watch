package com.othmane.watch

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager

object TorchController {
    private fun findFlashCameraId(cm: CameraManager): String? {
        return try {
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }

    fun setTorch(context: Context, enabled: Boolean) {
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val camId = findFlashCameraId(cm) ?: return
            cm.setTorchMode(camId, enabled)
            WatchRepository.update { it.copy(torchOn = enabled) }
        } catch (_: Exception) {
            WatchRepository.update { it.copy(torchOn = false) }
        }
    }

    fun toggle(context: Context) {
        setTorch(context, !WatchRepository.state.value.torchOn)
    }
}
