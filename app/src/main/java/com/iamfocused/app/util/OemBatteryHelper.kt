package com.iamfocused.app.util

import android.os.Build

object OemBatteryHelper {

    data class OemGuide(
        val manufacturerLabel: String,
        val stepsEn: String,
        val stepsBn: String
    )

    fun getDeviceGuide(): OemGuide {
        val brand = Build.MANUFACTURER.lowercase()
        return when {
            brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") -> OemGuide(
                manufacturerLabel = "Xiaomi / Redmi / Poco (HyperOS / MIUI)",
                stepsEn = "Open App Info → Battery saver → Choose 'No restrictions', and enable 'Autostart' so scheduled study slots never get killed.",
                stepsBn = "App Info → Battery saver → 'No restrictions' দিন এবং 'Autostart' চালু করুন যাতে নির্ধারিত পড়ার স্লট বন্ধ না হয়।"
            )
            brand.contains("oppo") || brand.contains("realme") || brand.contains("oneplus") -> OemGuide(
                manufacturerLabel = "Oppo / Realme / OnePlus",
                stepsEn = "Open App Info → Battery usage → Enable 'Allow background activity' and 'Allow auto-launch'.",
                stepsBn = "App Info → Battery usage → 'Allow background activity' এবং 'Allow auto-launch' চালু করুন।"
            )
            brand.contains("vivo") || brand.contains("iqoo") -> OemGuide(
                manufacturerLabel = "Vivo / iQOO",
                stepsEn = "Open App Info → Battery → Select 'Unrestricted' so background focus timers stay active.",
                stepsBn = "App Info → Battery → 'Unrestricted' নির্বাচন করুন।"
            )
            brand.contains("samsung") -> OemGuide(
                manufacturerLabel = "Samsung OneUI",
                stepsEn = "Open App Info → Battery → Select 'Unrestricted' to prevent Sleeping Apps from pausing your study timer.",
                stepsBn = "App Info → Battery → 'Unrestricted' দিন যাতে টাইমার থেমে না যায়।"
            )
            else -> OemGuide(
                manufacturerLabel = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
                stepsEn = "Open App Info → Battery → Set to 'Unrestricted' for reliable scheduled phone locking.",
                stepsBn = "সঠিক সময়ে ফোকাস লক চালু রাখতে App Info → Battery → 'Unrestricted' সেট করুন।"
            )
        }
    }
}

