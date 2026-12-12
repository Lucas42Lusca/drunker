package com.example.drunker.device

import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager

/** Tamanho máximo (px) e qualidade JPEG (0–100) da foto enviada. */
data class UploadSpec(val maxSize: Int, val quality: Int)

/** O que este telemóvel tem e consegue (adaptar a app ao aparelho). */
class DeviceInfo(context: Context) {

    val hasCamera: Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)

    val isLowRam: Boolean =
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isLowRamDevice

    /** Telemóvel fraco ou rede paga → foto mais pequena. Caso contrário → boa qualidade. */
    fun uploadSpec(metered: Boolean): UploadSpec =
        if (isLowRam || metered) UploadSpec(maxSize = 1024, quality = 70)
        else UploadSpec(maxSize = 1600, quality = 85)
}

