/*
 * Copyright 2025-2026 AxionOS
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
package com.android.launcher3

import android.content.Context
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import com.android.axion.blur.AxBlurConfig
import com.android.axion.iconloader.AdaptiveIconHelper
import com.android.axion.iconloader.ThemedIconSettings
import com.android.launcher3.EncryptionType
import com.android.launcher3.LauncherPrefs.Companion.backedUpItem
import com.android.launcher3.LauncherPrefs.Companion.nonRestorableItem
import kotlin.jvm.JvmField
import kotlin.math.roundToInt

object LauncherPrefsExt {
    @JvmField
    val ENABLE_TWOLINE_ALLAPPS_TOGGLE = backedUpItem("pref_enable_two_line_toggle", false)
    @JvmField val ENABLE_MINUS_ONE =
        backedUpItem("pref_enable_minus_one", true, EncryptionType.SECURE_SETTINGS)
    @JvmField val ADD_ICON_TO_HOME =
        backedUpItem(
            SessionCommitReceiver.ADD_ICON_PREFERENCE_KEY,
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_LOCK =
        backedUpItem("pref_workspace_lock", false, EncryptionType.SECURE_SETTINGS)
    @JvmField val WORKSPACE_GRID_COLUMNS =
        backedUpItem("pref_workspace_grid_columns", 0, EncryptionType.SECURE_SETTINGS)
    @JvmField val WORKSPACE_GRID_ROWS =
        backedUpItem("pref_workspace_grid_rows", 0, EncryptionType.SECURE_SETTINGS)
    @JvmField val WORKSPACE_HOTSEAT_ICONS =
        backedUpItem("pref_workspace_hotseat_icons", 0, EncryptionType.SECURE_SETTINGS)
    @JvmField val WORKSPACE_TABLET_PORTRAIT_GRID_COLUMNS =
        backedUpItem(
            "pref_workspace_tablet_portrait_grid_columns",
            0,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_TABLET_PORTRAIT_GRID_ROWS =
        backedUpItem(
            "pref_workspace_tablet_portrait_grid_rows",
            0,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_TABLET_PORTRAIT_HOTSEAT_ICONS =
        backedUpItem(
            "pref_workspace_tablet_portrait_hotseat_icons",
            0,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_TABLET_LANDSCAPE_GRID_COLUMNS =
        backedUpItem(
            "pref_workspace_tablet_landscape_grid_columns",
            0,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_TABLET_LANDSCAPE_GRID_ROWS =
        backedUpItem(
            "pref_workspace_tablet_landscape_grid_rows",
            0,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_TABLET_LANDSCAPE_HOTSEAT_ICONS =
        backedUpItem(
            "pref_workspace_tablet_landscape_hotseat_icons",
            0,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_ICON_SCALE =
        backedUpItem("pref_workspace_icon_scale", 100, EncryptionType.SECURE_SETTINGS)
    @JvmField val WORKSPACE_LABEL_SCALE =
        backedUpItem("pref_workspace_label_scale", 100, EncryptionType.SECURE_SETTINGS)
    @JvmField val WORKSPACE_WALLPAPER_SCROLLING =
        backedUpItem(
            "pref_workspace_wallpaper_scrolling",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val DISABLE_WALLPAPER_ZOOM =
        backedUpItem(
            "pref_disable_wallpaper_zoom",
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_SHOW_TOP_SHADOW =
        backedUpItem(
            "pref_workspace_show_top_shadow",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_SHOW_DOCK =
        backedUpItem(
            "pref_workspace_show_dock",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_DOCK_BACKGROUND =
        backedUpItem(
            "pref_workspace_dock_background",
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_DOCK_BORDER =
        backedUpItem(
            "pref_workspace_dock_border",
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val LAUNCHER_BLUR_ENABLED =
        backedUpItem(AxBlurConfig.KEY_LAUNCHER_BLUR_ENABLED, AxBlurConfig.DEFAULT_LAUNCHER_BLUR_ENABLED, EncryptionType.SECURE_SETTINGS)
    const val LAUNCHER_BLUR_MAX_RADIUS_PX = 175
    const val LAUNCHER_BLUR_MIN_RADIUS_PCT = AxBlurConfig.MIN_LAUNCHER_BLUR_RADIUS_PCT
    const val LAUNCHER_BLUR_MAX_RADIUS_PCT = AxBlurConfig.MAX_LAUNCHER_BLUR_RADIUS_PCT
    const val LAUNCHER_BLUR_DEFAULT_RADIUS_PCT = AxBlurConfig.DEFAULT_LAUNCHER_BLUR_RADIUS_PCT
    @JvmField val LAUNCHER_BLUR_RADIUS_PCT =
        backedUpItem(
            AxBlurConfig.KEY_LAUNCHER_BLUR_RADIUS_PCT,
            LAUNCHER_BLUR_DEFAULT_RADIUS_PCT,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val APP_LAUNCH_BLUR_ENABLED =
        backedUpItem(
            "pref_app_launch_blur_enabled",
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_ROUNDED_WIDGETS =
        backedUpItem(
            "pref_workspace_rounded_widgets",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_ALLOW_WIDGET_OVERLAP =
        backedUpItem(
            "pref_workspace_allow_widget_overlap",
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_FORCE_WIDGET_RESIZE =
        backedUpItem(
            "pref_workspace_force_widget_resize",
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val WORKSPACE_WIDGET_UNLIMITED_SIZE =
        backedUpItem(
            "pref_workspace_widget_unlimited_size",
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val HOTSEAT_SEARCH_BAR =
        backedUpItem("pref_hotseat_search_bar", true, EncryptionType.SECURE_SETTINGS)
    @JvmField val HOTSEAT_SEARCH_PROVIDER =
        backedUpItem("pref_hotseat_search_provider", "none", EncryptionType.SECURE_SETTINGS)
    @JvmField val WORKSPACE_DOUBLE_TAP_ACTION =
        backedUpItem(
            "pref_workspace_double_tap_action",
            "none",
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ICON_PACK_PACKAGE =
        backedUpItem("pref_icon_pack_package", "", EncryptionType.SECURE_SETTINGS)
    @JvmField val THEMED_ICONS_ENABLED =
        backedUpItem(
            ThemedIconSettings.KEY_THEMED_ICONS,
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val THEMED_ICON_PACK =
        backedUpItem("themed_icon_pack", "", EncryptionType.SECURE_SETTINGS)
    @JvmField val THEMED_ICON_SCALE =
        backedUpItem(
            ThemedIconSettings.KEY_ICON_SCALE,
            ThemedIconSettings.DEFAULT_ICON_SCALE,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val THEMED_ICON_BACKGROUND_COLOR =
        backedUpItem(
            ThemedIconSettings.KEY_BACKGROUND_COLOR,
            0,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val THEMED_ICON_BACKGROUND_COLOR_SOURCE =
        backedUpItem(
            ThemedIconSettings.KEY_BACKGROUND_COLOR_SOURCE,
            ThemedIconSettings.COLOR_PRESET_AXICONS,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val THEMED_ICON_FOREGROUND_COLOR =
        backedUpItem(
            ThemedIconSettings.KEY_FOREGROUND_COLOR,
            0,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val THEMED_ICON_FOREGROUND_COLOR_SOURCE =
        backedUpItem(
            ThemedIconSettings.KEY_FOREGROUND_COLOR_SOURCE,
            ThemedIconSettings.COLOR_PRESET_AXICONS,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val THEMED_ICON_COLOR_PRESET =
        backedUpItem(
            ThemedIconSettings.KEY_COLOR_PRESET,
            ThemedIconSettings.COLOR_PRESET_AXICONS,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ICON_OVERRIDES =
        backedUpItem("launcher_icon_overrides", "{}", EncryptionType.SECURE_SETTINGS)
    @JvmField val ALLAPPS_THEMED_ICONS =
        backedUpItem("pref_allapps_themed_icons", false, EncryptionType.SECURE_SETTINGS)
    @JvmField val DISABLE_ADAPTIVE_ICONS =
        backedUpItem("pref_disable_adaptive_icons", false, EncryptionType.SECURE_SETTINGS)
    @JvmField val DRAWER_OPEN_KEYBOARD =
        backedUpItem("pref_drawer_open_keyboard", false, EncryptionType.SECURE_SETTINGS)
    @JvmField val ALL_APPS_SEARCH_BAR_BOTTOM =
        backedUpItem("pref_all_apps_search_bar_bottom", false, EncryptionType.SECURE_SETTINGS)
    @JvmField val SHOW_DESKTOP_LABELS =
        backedUpItem("pref_desktop_show_labels", true, EncryptionType.SECURE_SETTINGS)
    @JvmField val SHOW_DRAWER_LABELS =
        backedUpItem("pref_drawer_show_labels", true, EncryptionType.SECURE_SETTINGS)
    @JvmField val ALL_APPS_DRAWER_COLUMNS =
        backedUpItem("pref_all_apps_drawer_columns", 0, EncryptionType.SECURE_SETTINGS)
    @JvmField val ALL_APPS_DRAWER_ICON_SCALE =
        backedUpItem(
            "pref_all_apps_drawer_icon_scale",
            100,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_DRAWER_LABEL_SCALE =
        backedUpItem(
            "pref_all_apps_drawer_label_scale",
            100,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_DRAWER_ROW_SCALE =
        backedUpItem(
            "pref_all_apps_drawer_row_scale",
            100,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_DRAWER_SIDE_PADDING_SCALE =
        backedUpItem(
            "pref_all_apps_drawer_side_padding_scale",
            100,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_REMEMBER_POSITION =
        backedUpItem(
            "pref_all_apps_remember_position",
            false,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SHOW_SCROLLBAR =
        backedUpItem("pref_all_apps_show_scrollbar", true, EncryptionType.SECURE_SETTINGS)
    @JvmField val ALL_APPS_HAPTIC_FEEDBACK =
        backedUpItem("pref_all_apps_haptic_feedback", true, EncryptionType.SECURE_SETTINGS)
    @JvmField val ALL_APPS_DRAWER_LAYOUT_MODE =
        backedUpItem("pref_app_drawer_layout_mode", 0, EncryptionType.SECURE_SETTINGS)
    @JvmField val PINNED_APPS =
        backedUpItem(
            "pref_all_apps_pinned_apps",
            emptySet<String>(),
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SMART_DRAWER_PINNED_APPS =
        backedUpItem(
            "pref_all_apps_smart_drawer_pinned_apps",
            emptySet<String>(),
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_FOLDERS =
        backedUpItem("pref_all_apps_folders", "[]", EncryptionType.SECURE_SETTINGS)
    @JvmField val ALL_APPS_SMART_DRAWER_FOLDERS =
        backedUpItem(
            "pref_all_apps_smart_drawer_folders",
            "[]",
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_APPS =
        backedUpItem(
            "pref_all_apps_search_result_apps",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_APP_ACTIONS =
        backedUpItem(
            "pref_all_apps_search_result_app_actions",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_QUICK_ANSWERS =
        backedUpItem(
            "pref_all_apps_search_result_quick_answers",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_SETTINGS =
        backedUpItem(
            "pref_all_apps_search_result_settings",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_CONTACTS =
        backedUpItem(
            "pref_all_apps_search_result_contacts",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_IMAGES =
        backedUpItem(
            "pref_all_apps_search_result_images",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_FILES =
        backedUpItem(
            "pref_all_apps_search_result_files",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_CALENDAR =
        backedUpItem(
            "pref_all_apps_search_result_calendar",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_WEB =
        backedUpItem(
            "pref_all_apps_search_result_web",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_IN_APPS =
        backedUpItem(
            "pref_all_apps_search_result_in_apps",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_RESULT_MEDIA =
        backedUpItem(
            "pref_all_apps_search_result_media",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_FUZZY_APPS =
        backedUpItem("pref_all_apps_search_fuzzy_apps", true, EncryptionType.SECURE_SETTINGS)
    @JvmField val ALL_APPS_SEARCH_MAX_APPS =
        backedUpItem("pref_all_apps_search_max_apps", 10, EncryptionType.SECURE_SETTINGS)
    @JvmField val ALL_APPS_SEARCH_MAX_APP_ACTIONS =
        backedUpItem(
            "pref_all_apps_search_max_app_actions",
            3,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_MAX_EXTERNAL_RESULTS =
        backedUpItem(
            "pref_all_apps_search_max_external_results",
            3,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_WEB_DELAY_MS =
        backedUpItem(
            "pref_all_apps_search_web_delay_ms",
            250,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val ALL_APPS_SEARCH_HISTORY =
        nonRestorableItem(
            "pref_all_apps_search_history",
            "[]",
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val SEARCH_HISTORY_ENABLED =
        backedUpItem(
            "pref_all_apps_search_history_enabled",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    const val ALL_APPS_DEFAULT_BG_OPACITY = 80
    @JvmField val ALL_APPS_BG_OPACITY =
        backedUpItem(
            "pref_all_apps_bg_opacity",
            ALL_APPS_DEFAULT_BG_OPACITY,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val SHOW_ALLAPPS_PREDICTIONS =
        backedUpItem("pref_all_apps_predictions", true, EncryptionType.SECURE_SETTINGS)
    @JvmField val SLEEP_GESTURE =
        backedUpItem("pref_sleep_gesture", false, EncryptionType.SECURE_SETTINGS)
    @JvmField val RECENTS_SHOW_LOCK_BUTTON =
        backedUpItem(
            "pref_recents_show_lock_button",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val RECENTS_SHOW_FREEFORM_BUTTON =
        backedUpItem(
            "pref_recents_show_freeform_button",
            true,
            EncryptionType.SECURE_SETTINGS,
        )
    const val RECENTS_OVERVIEW_SCRIM_DEFAULT_OPACITY = 70
    @JvmField val RECENTS_OVERVIEW_SCRIM_OPACITY =
        backedUpItem(
            "pulse_recents_overview_scrim_opacity",
            RECENTS_OVERVIEW_SCRIM_DEFAULT_OPACITY,
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val RECENTS_LOCKED_APPS =
        nonRestorableItem(
            "pref_recents_locked_apps",
            emptySet<String>(),
            EncryptionType.SECURE_SETTINGS,
        )
    @JvmField val AXION_SETTINGS_BACKUP_ITEMS: List<Item> = listOf(
        ENABLE_MINUS_ONE,
        ADD_ICON_TO_HOME,
        WORKSPACE_LOCK,
        WORKSPACE_GRID_COLUMNS,
        WORKSPACE_GRID_ROWS,
        WORKSPACE_HOTSEAT_ICONS,
        WORKSPACE_TABLET_PORTRAIT_GRID_COLUMNS,
        WORKSPACE_TABLET_PORTRAIT_GRID_ROWS,
        WORKSPACE_TABLET_PORTRAIT_HOTSEAT_ICONS,
        WORKSPACE_TABLET_LANDSCAPE_GRID_COLUMNS,
        WORKSPACE_TABLET_LANDSCAPE_GRID_ROWS,
        WORKSPACE_TABLET_LANDSCAPE_HOTSEAT_ICONS,
        WORKSPACE_ICON_SCALE,
        WORKSPACE_LABEL_SCALE,
        WORKSPACE_WALLPAPER_SCROLLING,
        DISABLE_WALLPAPER_ZOOM,
        WORKSPACE_SHOW_TOP_SHADOW,
        WORKSPACE_SHOW_DOCK,
        WORKSPACE_DOCK_BACKGROUND,
        WORKSPACE_DOCK_BORDER,
        LAUNCHER_BLUR_ENABLED,
        LAUNCHER_BLUR_RADIUS_PCT,
        APP_LAUNCH_BLUR_ENABLED,
        WORKSPACE_ROUNDED_WIDGETS,
        WORKSPACE_ALLOW_WIDGET_OVERLAP,
        WORKSPACE_FORCE_WIDGET_RESIZE,
        WORKSPACE_WIDGET_UNLIMITED_SIZE,
        HOTSEAT_SEARCH_BAR,
        HOTSEAT_SEARCH_PROVIDER,
        WORKSPACE_DOUBLE_TAP_ACTION,
        ICON_PACK_PACKAGE,
        THEMED_ICONS_ENABLED,
        THEMED_ICON_PACK,
        THEMED_ICON_SCALE,
        THEMED_ICON_BACKGROUND_COLOR,
        THEMED_ICON_BACKGROUND_COLOR_SOURCE,
        THEMED_ICON_FOREGROUND_COLOR,
        THEMED_ICON_FOREGROUND_COLOR_SOURCE,
        THEMED_ICON_COLOR_PRESET,
        ICON_OVERRIDES,
        ALLAPPS_THEMED_ICONS,
        DISABLE_ADAPTIVE_ICONS,
        DRAWER_OPEN_KEYBOARD,
        ALL_APPS_SEARCH_BAR_BOTTOM,
        SHOW_DESKTOP_LABELS,
        SHOW_DRAWER_LABELS,
        ALL_APPS_DRAWER_COLUMNS,
        ALL_APPS_DRAWER_ICON_SCALE,
        ALL_APPS_DRAWER_LABEL_SCALE,
        ALL_APPS_DRAWER_ROW_SCALE,
        ALL_APPS_DRAWER_SIDE_PADDING_SCALE,
        ALL_APPS_REMEMBER_POSITION,
        ALL_APPS_SHOW_SCROLLBAR,
        ALL_APPS_HAPTIC_FEEDBACK,
        ALL_APPS_DRAWER_LAYOUT_MODE,
        PINNED_APPS,
        ALL_APPS_SMART_DRAWER_PINNED_APPS,
        ALL_APPS_FOLDERS,
        ALL_APPS_SMART_DRAWER_FOLDERS,
        ALL_APPS_SEARCH_RESULT_APPS,
        ALL_APPS_SEARCH_RESULT_APP_ACTIONS,
        ALL_APPS_SEARCH_RESULT_QUICK_ANSWERS,
        ALL_APPS_SEARCH_RESULT_SETTINGS,
        ALL_APPS_SEARCH_RESULT_CONTACTS,
        ALL_APPS_SEARCH_RESULT_IMAGES,
        ALL_APPS_SEARCH_RESULT_FILES,
        ALL_APPS_SEARCH_RESULT_CALENDAR,
        ALL_APPS_SEARCH_RESULT_WEB,
        ALL_APPS_SEARCH_RESULT_IN_APPS,
        ALL_APPS_SEARCH_RESULT_MEDIA,
        ALL_APPS_SEARCH_FUZZY_APPS,
        ALL_APPS_SEARCH_MAX_APPS,
        ALL_APPS_SEARCH_MAX_APP_ACTIONS,
        ALL_APPS_SEARCH_MAX_EXTERNAL_RESULTS,
        ALL_APPS_SEARCH_WEB_DELAY_MS,
        ALL_APPS_BG_OPACITY,
        SHOW_ALLAPPS_PREDICTIONS,
        SLEEP_GESTURE,
        RECENTS_SHOW_LOCK_BUTTON,
        RECENTS_SHOW_FREEFORM_BUTTON,
        RECENTS_OVERVIEW_SCRIM_OPACITY,
    )
    @JvmStatic
    fun allAppsBackgroundAlpha(context: Context): Int {
        val opacity = allAppsOpacityPercent(context)
        return Utilities.boundToRange((opacity * 255f / 100f).roundToInt(), 0, 255)
    }

    @JvmStatic
    fun allAppsOpacityPercent(context: Context): Int {
        val opacity = ALL_APPS_BG_OPACITY.get(context)
        if (opacity > 100) {
            val normalized = Utilities.boundToRange(
                (opacity * 100f / 255f).roundToInt(),
                0,
                100,
            )
            LauncherPrefs.get(context).put(ALL_APPS_BG_OPACITY, normalized)
            return normalized
        }
        return Utilities.boundToRange(opacity, 0, 100)
    }

    @JvmStatic
    fun applyRecentsOverviewScrimOpacity(context: Context, color: Int): Int {
        val opacity = Utilities.boundToRange(
            RECENTS_OVERVIEW_SCRIM_OPACITY.get(context),
            0,
            100,
        )
        val alpha = Utilities.boundToRange(
            (Color.alpha(color) * opacity / 100f).roundToInt(),
            0,
            255,
        )
        return ColorUtils.setAlphaComponent(color, alpha)
    }

    @JvmStatic
    fun isAdaptiveDisabled(context: Context): Boolean =
        AdaptiveIconHelper.isAdaptiveDisabled(context)
}
