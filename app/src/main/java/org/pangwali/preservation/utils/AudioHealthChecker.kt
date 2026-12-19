package org.pangwali.preservation.utils

import org.json.JSONObject
import java.io.File

object AudioHealthChecker {

    data class HealthResult(
        val fileValid: Boolean,
        val durationOk: Boolean,
        val signalDetected: Boolean,
        val clippingDetected: Boolean,
        val noiseOk: Boolean,
        val warnings: List<String> = emptyList()
    ) {
        fun toJson(): String {
            val json = JSONObject()
            json.put("fileValid", fileValid)
            json.put("durationOk", durationOk)
            json.put("signalDetected", signalDetected)
            json.put("clippingDetected", clippingDetected)
            json.put("noiseOk", noiseOk)
            json.put("warnings", warnings.joinToString("|"))
            return json.toString()
        }
    }

    /**
     * Inspects a recording file and returns a health report.
     */
    fun checkHealth(audioFile: File, durationMs: Long): HealthResult {
        val warnings = mutableListOf<String>()
        
        val fileValid = audioFile.exists() && audioFile.length() > 44
        if (!fileValid) warnings.add("File missing or corrupt")
        
        val durationOk = durationMs > 1000 // At least 1 second
        if (!durationOk) warnings.add("Very short recording (${durationMs}ms)")
        
        // Placeholder for advanced DSP checks (RMS/Clipping)
        // In a real implementation, we'd read the PCM data.
        val signalDetected = true
        val clippingDetected = false
        val noiseOk = true
        
        return HealthResult(
            fileValid = fileValid,
            durationOk = durationOk,
            signalDetected = signalDetected,
            clippingDetected = clippingDetected,
            noiseOk = noiseOk,
            warnings = warnings
        )
    }
}
