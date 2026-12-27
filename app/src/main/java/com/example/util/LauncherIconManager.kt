package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.example.model.GlassThemePreset
import java.util.concurrent.atomic.AtomicBoolean

object LauncherIconManager {

    private val suppressNextSwitch = AtomicBoolean(false)

    fun suppressNextBackgroundSwitch() {
        suppressNextSwitch.set(true)
    }

    fun clearSuppression() {
        suppressNextSwitch.set(false)
    }

    fun consumeBackgroundSwitchSuppression(): Boolean = suppressNextSwitch.getAndSet(false)

    fun applyThemeIcon(context: Context, targetPreset: GlassThemePreset) {
        val pm = context.packageManager
        val packageName = context.packageName

        runCatching {
            val targetComponent = ComponentName(packageName, targetPreset.launcherAliasClassName)
            val targetEnabled = isEffectivelyEnabled(pm, packageName, targetPreset)

            // Skip PackageManager IPC entirely if the desired icon alias is already active.
            val anyOtherEnabled = GlassThemePreset.entries.any { preset ->
                preset != targetPreset && isEffectivelyEnabled(pm, packageName, preset)
            }
            if (targetEnabled && !anyOtherEnabled) return

            if (!targetEnabled || pm.getComponentEnabledSetting(targetComponent) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                pm.setComponentEnabledSetting(
                    targetComponent,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }

            GlassThemePreset.entries.forEach { preset ->
                if (preset != targetPreset) {
                    val component = ComponentName(packageName, preset.launcherAliasClassName)
                    if (pm.getComponentEnabledSetting(component) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                        pm.setComponentEnabledSetting(
                            component,
                            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                            PackageManager.DONT_KILL_APP,
                        )
                    }
                }
            }
        }
    }

    internal fun isEffectivelyEnabled(
        pm: PackageManager,
        packageName: String,
        preset: GlassThemePreset,
    ): Boolean {
        val state = pm.getComponentEnabledSetting(ComponentName(packageName, preset.launcherAliasClassName))
        return when (state) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> preset == GlassThemePreset.AMBER_STICKY
            else -> false
        }
    }
}
