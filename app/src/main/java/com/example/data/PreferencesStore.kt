package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pangadan_prefs")

data class FarmSettings(
    val overtimeHourlyRate: Double = 0.0, // 0 = auto (dailyWage / workHoursPerDay)
    val workHoursPerDay: Double = 8.0,
    val defaultDailyWage: Double = 700.0,
    val defaultLowStockThreshold: Double = 10.0,
    val vehicleServiceAlertKm: Double = 500.0,
    val defaultTaxPercent: Double = 0.0,
    val workerOtRates: Map<String, Double> = emptyMap()
) {
    fun effectiveOvertimeRate(workerId: String, dailyWage: Double): Double {
        val workerCustom = workerOtRates[workerId] ?: 0.0
        if (workerCustom > 0.0) return workerCustom
        if (overtimeHourlyRate > 0.0) return overtimeHourlyRate
        val shift = workHoursPerDay.coerceAtLeast(1.0)
        return dailyWage / shift
    }

    fun isCustomRateFor(workerId: String): Boolean =
        (workerOtRates[workerId] ?: 0.0) > 0.0 || overtimeHourlyRate > 0.0
}

class PreferencesStore(private val context: Context) {
    private val keyLang = stringPreferencesKey("app_language")
    private val keyOtRate = doublePreferencesKey("ot_hourly_rate")
    private val keyWorkHours = doublePreferencesKey("work_hours_per_day")
    private val keyDefaultWage = doublePreferencesKey("default_daily_wage")
    private val keyLowStock = doublePreferencesKey("default_low_stock")
    private val keyServiceAlertKm = doublePreferencesKey("vehicle_service_alert_km")
    private val keyTaxPct = doublePreferencesKey("default_tax_percent")
    private val keyWorkerOtMap = stringPreferencesKey("worker_ot_rates_json")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        val raw = prefs[keyLang] ?: "en"
        if (raw == "ml") AppLanguage.MALAYALAM else AppLanguage.ENGLISH
    }

    val settingsFlow: Flow<FarmSettings> = context.dataStore.data.map { prefs ->
        val rawMap = prefs[keyWorkerOtMap].orEmpty()
        val parsedMap = parseWorkerRates(rawMap)
        FarmSettings(
            overtimeHourlyRate = (prefs[keyOtRate] ?: 0.0).coerceAtLeast(0.0),
            workHoursPerDay = (prefs[keyWorkHours] ?: 8.0).coerceIn(1.0, 24.0),
            defaultDailyWage = (prefs[keyDefaultWage] ?: 700.0).coerceAtLeast(0.0),
            defaultLowStockThreshold = (prefs[keyLowStock] ?: 10.0).coerceAtLeast(0.0),
            vehicleServiceAlertKm = (prefs[keyServiceAlertKm] ?: 500.0).coerceAtLeast(0.0),
            defaultTaxPercent = (prefs[keyTaxPct] ?: 0.0).coerceIn(0.0, 100.0),
            workerOtRates = parsedMap
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[keyLang] = language.code
        }
    }

    suspend fun updateSettings(updated: FarmSettings) {
        context.dataStore.edit { prefs ->
            prefs[keyOtRate] = updated.overtimeHourlyRate.coerceAtLeast(0.0)
            prefs[keyWorkHours] = updated.workHoursPerDay.coerceIn(1.0, 24.0)
            prefs[keyDefaultWage] = updated.defaultDailyWage.coerceAtLeast(0.0)
            prefs[keyLowStock] = updated.defaultLowStockThreshold.coerceAtLeast(0.0)
            prefs[keyServiceAlertKm] = updated.vehicleServiceAlertKm.coerceAtLeast(0.0)
            prefs[keyTaxPct] = updated.defaultTaxPercent.coerceIn(0.0, 100.0)
            val json = JSONObject()
            updated.workerOtRates.forEach { (id, rate) ->
                if (rate > 0.0) json.put(id, rate)
            }
            prefs[keyWorkerOtMap] = json.toString()
        }
    }

    suspend fun setWorkerOvertimeRate(workerId: String, hourlyRate: Double) {
        if (workerId.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = parseWorkerRates(prefs[keyWorkerOtMap].orEmpty()).toMutableMap()
            if (hourlyRate > 0.0) current[workerId] = hourlyRate else current.remove(workerId)
            val json = JSONObject()
            current.forEach { (id, rate) -> json.put(id, rate) }
            prefs[keyWorkerOtMap] = json.toString()
        }
    }

    private fun parseWorkerRates(raw: String): Map<String, Double> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optDouble(k, 0.0)
                    if (v > 0.0) put(k, v)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
