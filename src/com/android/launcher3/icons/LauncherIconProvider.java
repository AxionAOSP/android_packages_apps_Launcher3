/*
 * Copyright (C) 2022 The Android Open Source Project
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
package com.android.launcher3.icons;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import android.graphics.Color;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.text.TextUtils;
import android.util.ArrayMap;
import android.util.Log;

import com.android.axion.iconprovider.AxIconEngine;
import com.android.axion.iconloader.ThemedIconItem;

import java.util.Calendar;
import com.android.launcher3.R;
import com.android.launcher3.config.FeatureFlags;
import com.android.launcher3.dagger.ApplicationContext;
import com.android.launcher3.dagger.LauncherAppSingleton;
import com.android.launcher3.graphics.ThemeManager;
import com.android.launcher3.icons.IconProvider.ThemeData;

import org.xmlpull.v1.XmlPullParser;

import java.util.Collections;
import java.util.Map;

import javax.inject.Inject;

/**
 * Extension of {@link IconProvider} with support for overriding theme icons
 */
@LauncherAppSingleton
public class LauncherIconProvider extends IconProvider {

    private static final String TAG = "LIconProvider";
    private static final Map<String, ThemeData> DISABLED_MAP = Collections.emptyMap();

    private Map<String, ThemeData> mThemedIconMap;

    protected final ThemeManager mThemeManager;

    @Inject
    public LauncherIconProvider(
            @ApplicationContext Context context,
            ThemeManager themeManager) {
        super(context);
        mThemeManager = themeManager;
        mThemedIconMap = FeatureFlags.USE_LOCAL_ICON_OVERRIDES.get() ? null : DISABLED_MAP;
    }

    @Override
    protected ThemeData getThemeDataForPackage(String packageName) {
        ThemedIconItem item = AxIconEngine.getThemedIconItem(mContext, packageName);
        if (item != null) {
            return new ThemeData(item.getResources(), item.getResId());
        }
        return getThemedIconMap().get(packageName);
    }

    @Override
    public void updateSystemState() {
        super.updateSystemState();
        mSystemState += AxIconEngine.getSystemState(mContext, mThemeManager.getIconState().toUniqueId());
    }

    @Override
    public Drawable getIcon(ComponentInfo info, int iconDpi) {
        if (info instanceof ActivityInfo activityInfo) {
            ComponentName componentName =
                    new ComponentName(activityInfo.packageName, activityInfo.name);
            Drawable customIcon =
                    AxIconEngine.resolveCustomOrPackIcon(mContext, componentName, iconDpi);
            if (customIcon != null) {
                return customIcon;
            }
            Drawable icon = super.getIcon(info, iconDpi);
            icon = AxIconEngine.processIcon(mContext, icon);
            ThemedIconItem externalItem = AxIconEngine.getThemedIconItem(mContext, componentName);
            ThemeData themeData = externalItem != null
                    ? new ThemeData(externalItem.getResources(), externalItem.getResId())
                    : getThemedIconMap().get(activityInfo.packageName);
            return applyThemeData(icon, themeData, externalItem != null, iconDpi);
        }
        return super.getIcon(info, iconDpi);
    }

    @Override
    public Drawable getIcon(ApplicationInfo info, int iconDpi) {
        Drawable icon = super.getIcon(info, iconDpi);
        icon = AxIconEngine.processIcon(mContext, icon);
        ThemedIconItem externalItem = AxIconEngine.getThemedIconItem(mContext, info.packageName);
        ThemeData themeData = externalItem != null
                ? new ThemeData(externalItem.getResources(), externalItem.getResId())
                : getThemedIconMap().get(info.packageName);
        return applyThemeData(icon, themeData, externalItem != null, iconDpi);
    }

    private Drawable applyThemeData(
            Drawable icon, ThemeData themeData, boolean forceOverride, int iconDpi) {
        if (icon == null || themeData == null || icon instanceof BaseIconFactory.Extender) {
            return icon;
        }
        if (icon instanceof AdaptiveIconDrawable adaptiveIcon) {
            if (!forceOverride && adaptiveIcon.getMonochrome() != null) {
                return icon;
            }
            Drawable themedIcon = loadThemedMonochrome(themeData, iconDpi);
            if (themedIcon != null) {
                return new AdaptiveIconDrawable(
                        adaptiveIcon.getBackground(), adaptiveIcon.getForeground(), themedIcon);
            }
            return icon;
        }
        if (forceOverride) {
            Drawable themedIcon = loadThemedMonochrome(themeData, iconDpi);
            if (themedIcon != null) {
                return new AdaptiveIconDrawable(
                        new ColorDrawable(Color.WHITE), wrapLegacyForeground(icon), themedIcon);
            }
        }
        return icon;
    }

    private Drawable loadThemedMonochrome(ThemeData td, int iconDpi) {
        try {
            String type = td.mResources.getResourceTypeName(td.mResID);
            int resId = td.mResID;
            if ("array".equals(type)) {
                TypedArray ta = td.mResources.obtainTypedArray(td.mResID);
                try {
                    int day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH) - 1;
                    resId = (day >= 0 && day < ta.length()) ? ta.getResourceId(day, 0) : 0;
                } finally {
                    ta.recycle();
                }
                if (resId == 0) return null;
                type = td.mResources.getResourceTypeName(resId);
            }
            if (!"drawable".equals(type) && !"mipmap".equals(type)) {
                return null;
            }
            Drawable d = iconDpi > 0
                    ? td.mResources.getDrawableForDensity(resId, iconDpi, null)
                    : td.mResources.getDrawable(resId, null);
            if (d == null) return null;
            d = d.mutate();
            d = new InsetDrawable(d, 0.2f);
            float extra = AdaptiveIconDrawable.getExtraInsetFraction();
            float inset = extra / (1f + 2f * extra);
            return new InsetDrawable(d, inset);
        } catch (Exception e) {
            Log.w(TAG, "Failed to load themed monochrome drawable", e);
            return null;
        }
    }

    private static Drawable wrapLegacyForeground(Drawable icon) {
        float extra = AdaptiveIconDrawable.getExtraInsetFraction();
        float scale = 0.7f / (1f + 2f * extra);
        float h = icon.getIntrinsicHeight();
        float w = icon.getIntrinsicWidth();
        float scaleX = scale;
        float scaleY = scale;
        if (h > w && w > 0f) {
            scaleX *= w / h;
        } else if (w > h && h > 0f) {
            scaleY *= h / w;
        }
        scaleX = (1f - scaleX) / 2f;
        scaleY = (1f - scaleY) / 2f;
        return new InsetDrawable(icon, scaleX, scaleY, scaleX, scaleY);
    }

    private Map<String, ThemeData> getThemedIconMap() {
        if (mThemedIconMap != null) {
            return mThemedIconMap;
        }
        ArrayMap<String, ThemeData> map = new ArrayMap<>();
        Resources res = mContext.getResources();
        try (XmlResourceParser parser = res.getXml(R.xml.grayscale_icon_map)) {
            final int depth = parser.getDepth();
            int type;
            while ((type = parser.next()) != XmlPullParser.START_TAG
                    && type != XmlPullParser.END_DOCUMENT);

            while (((type = parser.next()) != XmlPullParser.END_TAG
                    || parser.getDepth() > depth) && type != XmlPullParser.END_DOCUMENT) {
                if (type != XmlPullParser.START_TAG) {
                    continue;
                }
                if ("icon".equals(parser.getName())) {
                    String pkg = parser.getAttributeValue(null, "package");
                    int iconId = parser.getAttributeResourceValue(null, "drawable", 0);
                    if (iconId != 0 && !TextUtils.isEmpty(pkg) && !map.containsKey(pkg)) {
                        map.put(pkg, new ThemeData(res, iconId));
                    }
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Unable to parse icon map", e);
        }
        mThemedIconMap = map;
        return mThemedIconMap;
    }
}
