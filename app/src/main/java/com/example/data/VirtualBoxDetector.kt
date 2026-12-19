package com.example.data

import android.os.Build
import com.example.BuildConfig
import java.util.Locale

object VirtualBoxDetector {

    /**
     * Returns true ONLY for debug builds running inside an Android emulator / virtual box.
     * Production release builds and physical phones always return false.
     */
    fun isVirtualBoxDebugBuild(): Boolean {
        if (!BuildConfig.DEBUG) return false
        val fingerprint = Build.FINGERPRINT.lowercase(Locale.US)
        val model = Build.MODEL.lowercase(Locale.US)
        val manufacturer = Build.MANUFACTURER.lowercase(Locale.US)
        val brand = Build.BRAND.lowercase(Locale.US)
        val device = Build.DEVICE.lowercase(Locale.US)
        val product = Build.PRODUCT.lowercase(Locale.US)
        val hardware = Build.HARDWARE.lowercase(Locale.US)

        return fingerprint.startsWith("generic") ||
            fingerprint.startsWith("unknown") ||
            fingerprint.contains("emulator") ||
            fingerprint.contains("test-keys") && (hardware.contains("goldfish") || hardware.contains("ranchu")) ||
            model.contains("google_sdk") ||
            model.contains("emulator") ||
            model.contains("android sdk built for") ||
            model.contains("sdk_gphone") ||
            manufacturer.contains("genymotion") ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu") ||
            hardware.contains("vbox86") ||
            product.contains("sdk_gphone") ||
            product.contains("emulator") ||
            product.contains("simulator") ||
            product.contains("vbox86p") ||
            (brand.startsWith("generic") && device.startsWith("generic"))
    }
}
