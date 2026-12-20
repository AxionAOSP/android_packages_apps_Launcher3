/*
 * Copyright (C) 2025 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.launcher3.icons

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.Intent.ACTION_DATE_CHANGED
import android.content.Intent.ACTION_PACKAGE_CHANGED
import android.content.Intent.ACTION_PACKAGE_REMOVED
import android.content.Intent.ACTION_PACKAGE_REPLACED
import android.content.Intent.ACTION_TIMEZONE_CHANGED
import android.content.Intent.ACTION_TIME_CHANGED
import android.content.IntentFilter
import android.os.Process.myUserHandle
import android.os.UserHandle
import android.text.TextUtils
import com.android.launcher3.LauncherPrefChangeListener
import com.android.launcher3.LauncherPrefs
import com.android.launcher3.LauncherPrefsExt
import com.android.launcher3.R
import com.android.launcher3.concurrent.annotations.LightweightBackground
import com.android.launcher3.concurrent.annotations.LightweightBackgroundPriority
import com.android.launcher3.dagger.ApplicationContext
import com.android.launcher3.dagger.LauncherAppComponent
import com.android.axion.iconprovider.ThemedIconPackLoader
import com.android.axion.iconprovider.customicon.IconPackDrawableResolver
import com.android.axion.iconprovider.customicon.IconPackPreferenceStore
import com.android.launcher3.dagger.LauncherAppSingleton
import com.android.launcher3.pm.UserCache
import com.android.launcher3.util.DaggerSingletonObject
import com.android.launcher3.util.DaggerSingletonTracker
import com.android.launcher3.util.LooperExecutor
import com.android.launcher3.util.MutableListenableStream
import com.android.launcher3.util.PackageUserKey
import com.android.launcher3.util.SimpleBroadcastReceiver
import com.android.launcher3.util.SimpleBroadcastReceiver.Companion.actionsFilter
import javax.inject.Inject

/** Class to track changes to an app icon */
@LauncherAppSingleton
class IconChangeTracker
@Inject
constructor(
    @ApplicationContext context: Context,
    @LightweightBackground(LightweightBackgroundPriority.UI) executor: LooperExecutor,
    private val userCache: UserCache,
    private val prefs: LauncherPrefs,
    lifecycleTracker: DaggerSingletonTracker,
) {

    private val calendar = context.parseComponentOrNull(R.string.calendar_component_name)
    private val clock = context.parseComponentOrNull(R.string.clock_component_name)

    private val _changes = MutableListenableStream<PackageUserKey>()
    val changes = _changes.asListenable()

    init {
        val receiver =
            SimpleBroadcastReceiver(context = context, executor = executor) { handleIntent(it) }
        receiver.register(
            actionsFilter(
                ACTION_TIMEZONE_CHANGED,
                ACTION_TIME_CHANGED,
                ACTION_DATE_CHANGED,
                ACTION_THEME_CHANGED,
            )
        )
        lifecycleTracker.addCloseable(receiver)

        val pkgReceiver =
            SimpleBroadcastReceiver(context = context, executor = executor) { intent ->
                handlePackageIntent(context, intent)
            }
        val pkgFilter = IntentFilter().apply {
            addAction(ACTION_PACKAGE_REPLACED)
            addAction(ACTION_PACKAGE_REMOVED)
            addAction(ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        pkgReceiver.register(pkgFilter)
        lifecycleTracker.addCloseable(pkgReceiver)

        val prefListener = LauncherPrefChangeListener { key ->
            if (ICON_PREF_KEYS.contains(key)) {
                IconPackPreferenceStore.clearCache()
                IconPackDrawableResolver.clearCache(null)
                ThemedIconPackLoader.clearCache()
                dispatchAllIconsChanged()
            }
        }
        prefs.addListener(
            prefListener,
            LauncherPrefsExt.ICON_PACK_PACKAGE,
            LauncherPrefsExt.THEMED_ICONS_ENABLED,
            LauncherPrefsExt.THEMED_ICON_PACK,
            LauncherPrefsExt.THEMED_ICON_SCALE,
            LauncherPrefsExt.THEMED_ICON_BACKGROUND_COLOR,
            LauncherPrefsExt.THEMED_ICON_BACKGROUND_COLOR_SOURCE,
            LauncherPrefsExt.THEMED_ICON_FOREGROUND_COLOR,
            LauncherPrefsExt.THEMED_ICON_FOREGROUND_COLOR_SOURCE,
            LauncherPrefsExt.THEMED_ICON_COLOR_PRESET,
            LauncherPrefsExt.ICON_OVERRIDES,
            LauncherPrefsExt.DISABLE_ADAPTIVE_ICONS,
        )
        lifecycleTracker.addCloseable {
            prefs.removeListener(
                prefListener,
                LauncherPrefsExt.ICON_PACK_PACKAGE,
                LauncherPrefsExt.THEMED_ICONS_ENABLED,
                LauncherPrefsExt.THEMED_ICON_PACK,
                LauncherPrefsExt.THEMED_ICON_SCALE,
                LauncherPrefsExt.THEMED_ICON_BACKGROUND_COLOR,
                LauncherPrefsExt.THEMED_ICON_BACKGROUND_COLOR_SOURCE,
                LauncherPrefsExt.THEMED_ICON_FOREGROUND_COLOR,
                LauncherPrefsExt.THEMED_ICON_FOREGROUND_COLOR_SOURCE,
                LauncherPrefsExt.THEMED_ICON_COLOR_PRESET,
                LauncherPrefsExt.ICON_OVERRIDES,
                LauncherPrefsExt.DISABLE_ADAPTIVE_ICONS,
            )
        }
    }

    private fun handlePackageIntent(context: Context, intent: Intent) {
        val pkg = intent.data?.schemeSpecificPart ?: return
        val activeIconPack = IconPackPreferenceStore.getIconPackPackage(context)
        val activeThemedPack = IconPackPreferenceStore.getThemedIconPackPackage(context)
        if (pkg != activeIconPack && pkg != activeThemedPack) return
        val isPermanentRemoval =
            intent.action == ACTION_PACKAGE_REMOVED &&
                !intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)
        if (isPermanentRemoval) {
            if (pkg == activeIconPack) {
                IconPackPreferenceStore.setIconPackPackage(context, "")
            }
            if (pkg == activeThemedPack) {
                IconPackPreferenceStore.setThemedIconPackPackage(context, "")
            }
        }
        IconPackPreferenceStore.clearCache()
        IconPackDrawableResolver.clearCache(null)
        ThemedIconPackLoader.clearCache()
        dispatchAllIconsChanged()
    }

    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            ACTION_THEME_CHANGED -> {
                IconPackPreferenceStore.clearCache()
                IconPackDrawableResolver.clearCache(null)
                ThemedIconPackLoader.clearCache()
                dispatchAllIconsChanged()
            }

            ACTION_TIMEZONE_CHANGED -> {
                if (clock != null) notifyIconChanged(clock.packageName, myUserHandle())
                dispatchCalendarIconChanged()
            }

            ACTION_DATE_CHANGED,
            ACTION_TIME_CHANGED -> dispatchCalendarIconChanged()
        }
    }

    private fun dispatchCalendarIconChanged() {
        if (calendar != null)
            userCache.userProfiles.forEach { notifyIconChanged(calendar.packageName, it) }
    }

    /** Notifies icon change event for [packageName] corresponding to [user] */
    fun notifyIconChanged(packageName: String, user: UserHandle) {
        _changes.dispatchValue(PackageUserKey(packageName, user))
    }

    fun notifyAllIconsChanged() {
        dispatchAllIconsChanged()
    }

    private fun dispatchAllIconsChanged() {
        userCache.userProfiles.forEach { _changes.dispatchValue(PackageUserKey("", it)) }
    }

    companion object {
        private const val ACTION_THEME_CHANGED = "android.intent.action.THEME_ENGINE_CHANGED"
        @JvmField val INSTANCE = DaggerSingletonObject(LauncherAppComponent::getIconChangeTracker)
        private val ICON_PREF_KEYS = setOf(
            LauncherPrefsExt.ICON_PACK_PACKAGE.sharedPrefKey,
            LauncherPrefsExt.THEMED_ICONS_ENABLED.sharedPrefKey,
            LauncherPrefsExt.THEMED_ICON_PACK.sharedPrefKey,
            LauncherPrefsExt.THEMED_ICON_SCALE.sharedPrefKey,
            LauncherPrefsExt.THEMED_ICON_BACKGROUND_COLOR.sharedPrefKey,
            LauncherPrefsExt.THEMED_ICON_BACKGROUND_COLOR_SOURCE.sharedPrefKey,
            LauncherPrefsExt.THEMED_ICON_FOREGROUND_COLOR.sharedPrefKey,
            LauncherPrefsExt.THEMED_ICON_FOREGROUND_COLOR_SOURCE.sharedPrefKey,
            LauncherPrefsExt.THEMED_ICON_COLOR_PRESET.sharedPrefKey,
            LauncherPrefsExt.ICON_OVERRIDES.sharedPrefKey,
            LauncherPrefsExt.DISABLE_ADAPTIVE_ICONS.sharedPrefKey,
        )

        private fun Context.parseComponentOrNull(resId: Int): ComponentName? {
            val cn = getString(resId)
            return if (TextUtils.isEmpty(cn)) null else ComponentName.unflattenFromString(cn)
        }
    }
}
