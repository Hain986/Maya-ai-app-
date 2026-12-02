package com.example.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import android.util.Log
import com.example.model.BatteryTelemetry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "MayaBatteryMonitor"

class BatteryMonitor(
    private val context: Context,
    private val onLowBatteryAlert: (BatteryTelemetry) -> Unit
) {
    private val _battery = MutableStateFlow(readCurrentBatteryState())
    val battery: StateFlow<BatteryTelemetry> = _battery.asStateFlow()

    private var lowAlertSentForCycle = false
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val state = parseIntent(intent)
            _battery.value = state
            if (state.isLowPower && !state.isCharging && !lowAlertSentForCycle) {
                lowAlertSentForCycle = true
                onLowBatteryAlert(state)
            } else if (!state.isLowPower || state.isCharging) {
                lowAlertSentForCycle = false
            }
        }
    }

    fun start() {
        if (registered) return
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_BATTERY_LOW)
                addAction(Intent.ACTION_BATTERY_OKAY)
                addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            }
            val sticky = context.registerReceiver(receiver, filter)
            registered = true
            val initial = parseIntent(sticky)
            _battery.value = initial
            if (initial.isLowPower && !initial.isCharging && !lowAlertSentForCycle) {
                lowAlertSentForCycle = true
                onLowBatteryAlert(initial)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register battery monitor", e)
        }
    }

    fun stop() {
        if (!registered) return
        try {
            context.unregisterReceiver(receiver)
        } catch (e: Exception) {
            Log.w(TAG, "Error unregistering battery monitor", e)
        } finally {
            registered = false
        }
    }

    fun refreshNow(): BatteryTelemetry {
        val fresh = readCurrentBatteryState()
        _battery.value = fresh
        return fresh
    }

    private fun readCurrentBatteryState(): BatteryTelemetry {
        val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return parseIntent(sticky)
    }

    private fun parseIntent(intent: Intent?): BatteryTelemetry {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val powerSave = pm?.isPowerSaveMode == true

        val levelPct = if (intent != null && intent.hasExtra(BatteryManager.EXTRA_LEVEL)) {
            val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
            if (lvl >= 0) ((lvl * 100f) / scale).toInt().coerceIn(0, 100)
            else bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
        } else {
            bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
        }

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            bm?.isCharging == true

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0
        val tempC = tempTenths / 10f

        val isLow = intent?.action == Intent.ACTION_BATTERY_LOW || (!charging && levelPct <= 20)

        return BatteryTelemetry(
            levelPercent = levelPct,
            isCharging = charging,
            isPowerSaveMode = powerSave,
            isLowPower = isLow,
            temperatureCelsius = tempC
        )
    }
}
