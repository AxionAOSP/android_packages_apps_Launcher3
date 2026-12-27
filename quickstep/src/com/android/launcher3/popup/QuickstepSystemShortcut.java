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
package com.android.launcher3.popup;

import android.view.View;
import android.app.FreeformLauncher;
import android.content.ComponentName;
import android.view.AxFreeformWindowingHelper;

import com.android.launcher3.R;
import com.android.launcher3.model.data.ItemInfo;
import com.android.launcher3.splitscreen.SplitShortcut;
import com.android.launcher3.uioverrides.QuickstepLauncher;
import com.android.launcher3.util.SplitConfigurationOptions.SplitPositionOption;
import com.android.quickstep.SystemUiProxy;

/** {@link SystemShortcut.Factory} implementation to create workspace split shortcuts */
public interface QuickstepSystemShortcut {

    String TAG = "QuickstepSystemShortcut";

    static SystemShortcut.Factory<QuickstepLauncher> getSplitSelectShortcutByPosition(
            SplitPositionOption position) {
        return (activity, itemInfo, originalView) ->
                new QuickstepSystemShortcut.SplitSelectSystemShortcut(activity, itemInfo,
                        originalView, position);
    }

    SystemShortcut.Factory<QuickstepLauncher> FREEFORM =
            (activity, itemInfo, originalView) -> {
                String pkg = itemInfo != null ? itemInfo.getTargetPackage() : null;
                if (originalView == null || pkg == null
                        || AxFreeformWindowingHelper.isPackageBlacklisted(pkg)) {
                    return null;
                }
                return new FreeformAppSystemShortcut(activity, itemInfo, originalView);
            };

    SystemShortcut.Factory<QuickstepLauncher> FORCE_STOP =
            (activity, itemInfo, originalView) -> {
                if (originalView == null || itemInfo.getTargetPackage() == null
                        || !SystemUiProxy.INSTANCE.get(activity).isActive()) {
                    return null;
                }
                return new ForceStopSystemShortcut(activity, itemInfo, originalView);
            };

    class SplitSelectSystemShortcut extends SplitShortcut<QuickstepLauncher> {

        public SplitSelectSystemShortcut(QuickstepLauncher launcher, ItemInfo itemInfo,
                View originalView, SplitPositionOption position) {
            super(position.iconResId, position.textResId, launcher, itemInfo, originalView,
                    position);
        }
    }

    class ForceStopSystemShortcut extends SystemShortcut<QuickstepLauncher> {

        ForceStopSystemShortcut(QuickstepLauncher launcher, ItemInfo itemInfo, View originalView) {
            super(R.drawable.ic_gm_close_24, R.string.recent_task_option_force_stop, launcher,
                    itemInfo, originalView);
        }

        @Override
        public void onClick(View view) {
            String packageName = mItemInfo.getTargetPackage();
            if (packageName == null) {
                return;
            }
            dismissTaskMenuView();
            SystemUiProxy.INSTANCE.get(mTarget).forceStopPackage(packageName,
                    mItemInfo.user.getIdentifier());
        }
    }

    class FreeformAppSystemShortcut extends SystemShortcut<QuickstepLauncher> {

        FreeformAppSystemShortcut(QuickstepLauncher launcher, ItemInfo itemInfo,
                View originalView) {
            super(R.drawable.ic_caption_desktop_button_foreground,
                    R.string.recent_task_option_freeform, launcher, itemInfo, originalView);
        }

        @Override
        public void onClick(View view) {
            String packageName = mItemInfo.getTargetPackage();
            if (packageName == null) {
                return;
            }
            android.graphics.Rect startBounds = null;
            if (mOriginalView != null && mOriginalView.getWidth() > 0) {
                int[] loc = new int[2];
                mOriginalView.getLocationOnScreen(loc);
                startBounds = new android.graphics.Rect(
                        loc[0], loc[1],
                        loc[0] + mOriginalView.getWidth(),
                        loc[1] + mOriginalView.getHeight());
            }
            dismissTaskMenuView();
            int userId = mItemInfo.user != null
                    ? mItemInfo.user.getIdentifier()
                    : android.os.UserHandle.myUserId();
            ComponentName component = mItemInfo.getTargetComponent();
            android.app.axfreeform.AxFreeformManager.launch(
                    component != null ? component.getPackageName() : packageName,
                    component != null ? component.getClassName() : null,
                    userId,
                    startBounds);
        }
    }
}
