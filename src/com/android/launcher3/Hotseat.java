/*
 * Copyright (C) 2011 The Android Open Source Project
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

package com.android.launcher3;

import static android.view.View.MeasureSpec.makeMeasureSpec;

import static com.android.launcher3.LauncherAnimUtils.VIEW_TRANSLATE_X;
import static com.android.launcher3.util.MultiTranslateDelegate.INDEX_BUBBLE_ADJUSTMENT_ANIM;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewDebug;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.IntDef;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;

import com.android.axion.blur.AxBlurColors;
import com.android.launcher3.ShortcutAndWidgetContainer.TranslationProvider;
import com.android.launcher3.celllayout.CellLayoutLayoutParams;
import com.android.launcher3.folder.FolderIcon;
import com.android.launcher3.graphics.AxBackdropBlurSurface;
import com.android.launcher3.graphics.ShapeDelegate;
import com.android.launcher3.graphics.ThemeManager;
import com.android.launcher3.model.data.ItemInfo;
import com.android.launcher3.util.HorizontalInsettableView;
import com.android.launcher3.util.LauncherBindableItemsContainer.ItemOperator;
import com.android.launcher3.util.MultiPropertyFactory;
import com.android.launcher3.util.MultiPropertyFactory.MultiProperty;
import com.android.launcher3.util.MultiTranslateDelegate;
import com.android.launcher3.util.MultiValueAlpha;
import com.android.launcher3.views.ActivityContext;

import java.io.PrintWriter;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Arrays;

/**
 * View class that represents the bottom row of the home screen.
 */
public class Hotseat extends CellLayout implements Insettable {

    public static final int ALPHA_CHANNEL_TASKBAR_ALIGNMENT = 0;
    public static final int ALPHA_CHANNEL_PREVIEW_RENDERER = 1;
    public static final int ALPHA_CHANNEL_TASKBAR_STASH = 2;
    public static final int ALPHA_CHANNEL_ASSISTANT_VISIBILITY = 3;
    public static final int ALPHA_CHANNEL_DOCK_VISIBILITY = 4;
    public static final int ALPHA_CHANNEL_CHANNELS_COUNT = 5;

    @Retention(RetentionPolicy.RUNTIME)
    @IntDef({ALPHA_CHANNEL_TASKBAR_ALIGNMENT, ALPHA_CHANNEL_PREVIEW_RENDERER,
            ALPHA_CHANNEL_TASKBAR_STASH, ALPHA_CHANNEL_ASSISTANT_VISIBILITY,
            ALPHA_CHANNEL_DOCK_VISIBILITY})
    public @interface HotseatQsbAlphaId {
    }

    public static final int ICONS_TRANSLATION_X_NAV_BAR_ALIGNMENT = 0;
    public static final int ICONS_TRANSLATION_X_CHANNELS_COUNT = 1;

    @Retention(RetentionPolicy.RUNTIME)
    @IntDef({ICONS_TRANSLATION_X_NAV_BAR_ALIGNMENT})
    public @interface IconsTranslationX {
    }

    // Ratio of empty space, qsb should take up to appear visually centered.
    public static final float QSB_CENTER_FACTOR = .325f;
    private static final int BUBBLE_BAR_ADJUSTMENT_ANIMATION_DURATION_MS = 250;

    @ViewDebug.ExportedProperty(category = "launcher")
    private boolean mHasVerticalHotseat;
    private Workspace<?> mWorkspace;
    private boolean mSendTouchToWorkspace;
    private final MultiValueAlpha mIconsAlphaChannels;
    private final MultiValueAlpha mQsbAlphaChannels;

    private @Nullable MultiProperty mQsbTranslationX;

    private final MultiPropertyFactory mIconsTranslationXFactory;

    private static final float DOCK_ICON_VISIBLE_FACTOR = 0.92f;
    private static final float DOCK_PILL_RADIAL_PAD_DP = 12f;
    private static final float DOCK_PILL_MIN_PAD_DP = 4f;
    private static final float DOCK_PILL_TOP_HEADROOM_DP = 24f;
    private static final float DOCK_PILL_EDGE_MARGIN_DP = 8f;
    private static final float DOCK_PILL_QSB_GAP_DP = 6f;

    private final View mQsb;
    private final Rect mInsets = new Rect();
    private final Rect mTempIconBounds = new Rect();
    private final RectF mDockPillBounds = new RectF();
    private final RectF mDockPillStrokeBounds = new RectF();
    private final float[] mDockPillRadii = new float[8];
    private final Paint mDockPillFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDockPillStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Object mDockPillBlurKey = new Object();
    @Nullable private AxBackdropBlurSurface mBlurSurface;
    private boolean mDockBackgroundEnabled;
    private boolean mDockBorderEnabled;

    private final LauncherPrefChangeListener mDockPrefListener = key -> {
        if (LauncherPrefsExt.WORKSPACE_DOCK_BACKGROUND.getSharedPrefKey().equals(key)) {
            mDockBackgroundEnabled = LauncherPrefs.get(getContext())
                    .get(LauncherPrefsExt.WORKSPACE_DOCK_BACKGROUND);
            if (!mDockBackgroundEnabled && mBlurSurface != null) {
                mBlurSurface.release();
            }
            invalidate();
        } else if (LauncherPrefsExt.WORKSPACE_DOCK_BORDER.getSharedPrefKey().equals(key)) {
            mDockBorderEnabled = LauncherPrefs.get(getContext())
                    .get(LauncherPrefsExt.WORKSPACE_DOCK_BORDER);
            invalidate();
        } else if (LauncherPrefsExt.LAUNCHER_BLUR_ENABLED.getSharedPrefKey().equals(key)
                || LauncherPrefsExt.LAUNCHER_BLUR_RADIUS_PCT.getSharedPrefKey().equals(key)) {
            if (!LauncherPrefs.get(getContext()).get(LauncherPrefsExt.LAUNCHER_BLUR_ENABLED)
                    && mBlurSurface != null) {
                mBlurSurface.release();
            }
            invalidate();
        } else if (LauncherPrefsExt.WORKSPACE_SHOW_DOCK.getSharedPrefKey().equals(key)) {
            refreshDockLayout();
        } else if (ThemeManager.PREF_ICON_SHAPE.getSharedPrefKey().equals(key)) {
            invalidate();
        }
    };

    public Hotseat(Context context) {
        this(context, null);
    }

    public Hotseat(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public Hotseat(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
        mQsb = LayoutInflater.from(context).inflate(R.layout.qsb_container_hotseat, this, false);

        addView(mQsb);
        mIconsAlphaChannels = new MultiValueAlpha(getShortcutsAndWidgets(),
                ALPHA_CHANNEL_CHANNELS_COUNT);
        mIconsAlphaChannels.setUpdateVisibility(true);
        if (mQsb instanceof Reorderable qsbReorderable) {
            mQsbTranslationX = qsbReorderable.getTranslateDelegate()
                    .getTranslationX(MultiTranslateDelegate.INDEX_NAV_BAR_ANIM);
        }
        mIconsTranslationXFactory = new MultiPropertyFactory<>(getShortcutsAndWidgets(),
                VIEW_TRANSLATE_X, ICONS_TRANSLATION_X_CHANNELS_COUNT, Float::sum);
        mQsbAlphaChannels = new MultiValueAlpha(mQsb, ALPHA_CHANNEL_CHANNELS_COUNT);
        mQsbAlphaChannels.setUpdateVisibility(true);
        mDockPillFillPaint.setStyle(Paint.Style.FILL);
        mDockPillStrokePaint.setStyle(Paint.Style.STROKE);
        LauncherPrefs initPrefs = LauncherPrefs.get(context);
        mDockBackgroundEnabled = initPrefs.get(LauncherPrefsExt.WORKSPACE_DOCK_BACKGROUND);
        mDockBorderEnabled = initPrefs.get(LauncherPrefsExt.WORKSPACE_DOCK_BORDER);
        applyDockVisibility(mActivity.getDeviceProfile());
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        LauncherPrefs prefs = LauncherPrefs.get(getContext());
        prefs.addListener(
                mDockPrefListener,
                LauncherPrefsExt.WORKSPACE_DOCK_BACKGROUND,
                LauncherPrefsExt.WORKSPACE_DOCK_BORDER,
                LauncherPrefsExt.WORKSPACE_SHOW_DOCK,
                LauncherPrefsExt.LAUNCHER_BLUR_ENABLED,
                LauncherPrefsExt.LAUNCHER_BLUR_RADIUS_PCT,
                ThemeManager.PREF_ICON_SHAPE);
        mDockBackgroundEnabled = prefs.get(LauncherPrefsExt.WORKSPACE_DOCK_BACKGROUND);
        mDockBorderEnabled = prefs.get(LauncherPrefsExt.WORKSPACE_DOCK_BORDER);
        applyDockVisibility(mActivity.getDeviceProfile());
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        LauncherPrefs.get(getContext()).removeListener(
                mDockPrefListener,
                LauncherPrefsExt.WORKSPACE_DOCK_BACKGROUND,
                LauncherPrefsExt.WORKSPACE_DOCK_BORDER,
                LauncherPrefsExt.WORKSPACE_SHOW_DOCK,
                LauncherPrefsExt.LAUNCHER_BLUR_ENABLED,
                LauncherPrefsExt.LAUNCHER_BLUR_RADIUS_PCT,
                ThemeManager.PREF_ICON_SHAPE);
        if (mBlurSurface != null) {
            mBlurSurface.release();
        }
        super.onDetachedFromWindow();
    }

    private AxBackdropBlurSurface getOrCreateBlurSurface() {
        if (mBlurSurface == null) {
            mBlurSurface = new AxBackdropBlurSurface(this, mActivity);
        }
        return mBlurSurface;
    }

    private void applyDockVisibility(DeviceProfile grid) {
        boolean showDock = grid.isHotseatEnabled();
        mIconsAlphaChannels.setUpdateVisibility(showDock);
        setIconsAlpha(showDock ? 1f : 0f, ALPHA_CHANNEL_DOCK_VISIBILITY);
        ShortcutAndWidgetContainer icons = getShortcutsAndWidgets();
        if (!showDock) {
            icons.setVisibility(View.GONE);
            if (mBlurSurface != null) {
                mBlurSurface.release();
            }
        } else if (icons.getVisibility() == View.GONE) {
            icons.setVisibility(icons.getAlpha() > 0f ? View.VISIBLE : View.INVISIBLE);
        }
    }

    /** Provides translation X for hotseat icons for the channel. */
    public MultiProperty getIconsTranslationX(@IconsTranslationX int channelId) {
        return mIconsTranslationXFactory.get(channelId);
    }

    /** Provides translation X for hotseat Qsb. */
    @Nullable
    public MultiProperty getQsbTranslationX() {
        return mQsbTranslationX;
    }

    /**
     * Returns orientation specific cell X given invariant order in the hotseat
     */
    public int getCellXFromOrder(int rank) {
        return mHasVerticalHotseat ? 0 : rank;
    }

    /**
     * Returns orientation specific cell Y given invariant order in the hotseat
     */
    public int getCellYFromOrder(int rank) {
        return mHasVerticalHotseat ? (getCountY() - (rank + 1)) : 0;
    }

    boolean isHasVerticalHotseat() {
        return mHasVerticalHotseat;
    }

    public void resetLayout(boolean hasVerticalHotseat) {
        ActivityContext activityContext = ActivityContext.lookupContext(getContext());
        boolean bubbleBarEnabled = activityContext.isBubbleBarEnabled();
        boolean hasBubbles = activityContext.hasBubbles();
        removeAllViewsInLayout();
        mHasVerticalHotseat = hasVerticalHotseat;
        DeviceProfile dp = mActivity.getDeviceProfile();

        if (bubbleBarEnabled) {
            if (dp.shouldAdjustHotseatForBubbleBar(getContext(), hasBubbles)) {
                getShortcutsAndWidgets().setTranslationProvider(
                        cellX -> dp.getHotseatAdjustedTranslation(getContext(), cellX));
                if (dp.isHotseatQsbEnabled()
                        && dp.hotseatQsbWidth > 0
                        && mQsb instanceof HorizontalInsettableView) {
                    HorizontalInsettableView insettableQsb = (HorizontalInsettableView) mQsb;
                    final float insetFraction =
                            (float) dp.getWorkspaceIconProfile().getIconSizePx()
                                    / dp.hotseatQsbWidth;
                    // post this to the looper so that QSB has a chance to redraw itself, e.g.
                    // after device rotation
                    mQsb.post(() -> insettableQsb.setHorizontalInsets(insetFraction));
                }
            } else {
                getShortcutsAndWidgets().setTranslationProvider(null);
                if (mQsb instanceof HorizontalInsettableView) {
                    ((HorizontalInsettableView) mQsb).setHorizontalInsets(0);
                }
            }
        }

        resetCellSize(dp);
        if (hasVerticalHotseat) {
            setGridSize(1, dp.numShownHotseatIcons);
        } else {
            setGridSize(dp.numShownHotseatIcons, 1);
        }
        applyDockVisibility(dp);
    }

    /**
     * Adjust the hotseat icons for the bubble bar.
     *
     * <p>When the bubble bar becomes visible, if needed, this method animates the hotseat icons
     * to reduce the spacing between them and make room for the bubble bar. The QSB width is
     * animated as well to align with the hotseat icons.
     *
     * <p>When the bubble bar goes away, any adjustments that were previously made are reversed.
     */
    public void adjustForBubbleBar(boolean isBubbleBarVisible) {
        DeviceProfile dp = mActivity.getDeviceProfile();
        boolean shouldAdjust = isBubbleBarVisible
                && dp.shouldAdjustHotseatOrQsbForBubbleBar(getContext());
        boolean shouldAdjustHotseat = shouldAdjust
                && dp.shouldAlignBubbleBarWithHotseat();
        ShortcutAndWidgetContainer icons = getShortcutsAndWidgets();
        // update the translation provider for future layout passes of hotseat icons.
        if (shouldAdjustHotseat) {
            icons.setTranslationProvider(
                    cellX -> dp.getHotseatAdjustedTranslation(getContext(), cellX));
        } else {
            icons.setTranslationProvider(null);
        }
        AnimatorSet animatorSet = new AnimatorSet();
        for (int i = 0; i < icons.getChildCount(); i++) {
            View child = icons.getChildAt(i);
            if (child.getLayoutParams() instanceof CellLayoutLayoutParams lp) {
                float tx = shouldAdjustHotseat
                        ? dp.getHotseatAdjustedTranslation(getContext(), lp.getCellX()) : 0;
                if (child instanceof Reorderable) {
                    MultiTranslateDelegate mtd = ((Reorderable) child).getTranslateDelegate();
                    animatorSet.play(
                            mtd.getTranslationX(INDEX_BUBBLE_ADJUSTMENT_ANIM).animateToValue(tx));
                } else {
                    animatorSet.play(ObjectAnimator.ofFloat(child, VIEW_TRANSLATE_X, tx));
                }
            }
        }
        //TODO(b/381109832) refactor & simplify adjustment logic
        boolean shouldAdjustQsb =
                dp.isHotseatQsbEnabled()
                        && dp.hotseatQsbWidth > 0
                        && (shouldAdjustHotseat
                                || (shouldAdjust && dp.shouldAlignBubbleBarWithQSB()));
        if (mQsb instanceof HorizontalInsettableView horizontalInsettableQsb) {
            final float currentInsetFraction = horizontalInsettableQsb.getHorizontalInsets();
            final float targetInsetFraction = shouldAdjustQsb
                    ? (float) dp.getWorkspaceIconProfile().getIconSizePx() / dp.hotseatQsbWidth : 0;
            ValueAnimator qsbAnimator =
                    ValueAnimator.ofFloat(currentInsetFraction, targetInsetFraction);
            qsbAnimator.addUpdateListener(animation -> {
                float insetFraction = (float) animation.getAnimatedValue();
                horizontalInsettableQsb.setHorizontalInsets(insetFraction);
            });
            animatorSet.play(qsbAnimator);
        }
        animatorSet.setDuration(BUBBLE_BAR_ADJUSTMENT_ANIMATION_DURATION_MS).start();
    }

    @Override
    protected int getTranslationXForCell(int cellX, int cellY) {
        TranslationProvider translationProvider = getShortcutsAndWidgets().getTranslationProvider();
        if (translationProvider == null) return 0;
        return (int) translationProvider.getTranslationX(cellX);
    }

    @Override
    public void setInsets(Rect insets) {
        mInsets.set(insets);
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
        DeviceProfile grid = mActivity.getDeviceProfile();
        grid.updateHotseatEnabled(getContext());
        grid.updateHotseatQsbEnabled(getContext());
        applyDockVisibility(grid);
        int extraTopInset = 0;

        if (grid.isVerticalBarLayout()) {
            mQsb.setVisibility(View.GONE);
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            if (grid.isSeascape()) {
                lp.gravity = Gravity.LEFT;
                lp.width = grid.hotseatBarSizePx + insets.left;
            } else {
                lp.gravity = Gravity.RIGHT;
                lp.width = grid.hotseatBarSizePx + insets.right;
            }
        } else {
            boolean showQsb = grid.isHotseatQsbEnabled();
            mQsb.setVisibility(showQsb ? View.VISIBLE : View.GONE);
            lp.gravity = Gravity.BOTTOM;
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            if (showQsb) {
                extraTopInset = Math.max(0,
                        (grid.getQsbOffsetY() + grid.getHotseatQsbHeight())
                                - grid.hotseatBarSizePx);
            }
            if (grid.isHotseatEnabled()) {
                int dockHeadroom = Math.round(
                        DOCK_PILL_TOP_HEADROOM_DP * getResources().getDisplayMetrics().density);
                extraTopInset = Math.max(extraTopInset, dockHeadroom);
            }
            lp.height = grid.hotseatBarSizePx + extraTopInset;
        }

        Rect padding = grid.getHotseatLayoutPadding(getContext());
        setPadding(padding.left, padding.top + extraTopInset, padding.right, padding.bottom);
        setLayoutParams(lp);
        InsettableFrameLayout.dispatchInsets(this, insets);
    }

    public void refreshQsbLayout() {
        boolean changed = mActivity.getDeviceProfile().updateHotseatQsbEnabled(getContext());
        if (changed) {
            dispatchHotseatProfileChanged();
        }
        requestLayout();
    }

    private void refreshDockLayout() {
        DeviceProfile dp = mActivity.getDeviceProfile();
        boolean changed = dp.updateHotseatEnabled(getContext());
        applyDockVisibility(dp);
        if (changed) {
            dispatchHotseatProfileChanged();
        }
        requestLayout();
        invalidate();
    }

    private void dispatchHotseatProfileChanged() {
        View rootView = mActivity.getRootView();
        if (rootView instanceof LauncherRootView launcherRootView) {
            launcherRootView.dispatchInsets();
        } else {
            setInsets(mInsets);
        }
        mActivity.dispatchDeviceProfileChanged();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        drawDockBackground(canvas);
        super.dispatchDraw(canvas);
    }

    private void drawDockBackground(Canvas canvas) {
        if (!mDockBackgroundEnabled) {
            return;
        }
        DeviceProfile dp = mActivity.getDeviceProfile();
        if (!dp.isHotseatEnabled()) {
            return;
        }
        ShortcutAndWidgetContainer icons = getShortcutsAndWidgets();
        if (icons.getVisibility() != View.VISIBLE) {
            return;
        }
        float iconsAlpha = icons.getAlpha();
        if (iconsAlpha <= 0.01f) {
            return;
        }
        int countX = getCountX();
        int countY = getCountY();
        int cellW = getCellWidth();
        int cellH = getCellHeight();
        if (countX <= 0 || countY <= 0 || cellW <= 0 || cellH <= 0
                || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }

        float density = getResources().getDisplayMetrics().density;
        float iconSize = dp.getWorkspaceIconProfile().getIconSizePx();
        float visibleIconRadius = iconSize * DOCK_ICON_VISIBLE_FACTOR * 0.5f;
        float desiredPad = DOCK_PILL_RADIAL_PAD_DP * density;
        float minPad = DOCK_PILL_MIN_PAD_DP * density;
        float edgeMargin = DOCK_PILL_EDGE_MARGIN_DP * density;
        float qsbGap = DOCK_PILL_QSB_GAP_DP * density;

        float iconCenterOffsetX = cellW * 0.5f;
        float iconCenterOffsetY = cellH * 0.5f;
        for (int i = 0, childCount = icons.getChildCount(); i < childCount; i++) {
            View child = icons.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || child.getWidth() <= 0) {
                continue;
            }
            if (child instanceof BubbleTextView btv) {
                btv.getIconBounds(mTempIconBounds);
                if (!mTempIconBounds.isEmpty()) {
                    iconCenterOffsetX = mTempIconBounds.exactCenterX();
                    iconCenterOffsetY = mTempIconBounds.exactCenterY();
                    break;
                }
            } else if (child instanceof FolderIcon folderIcon) {
                folderIcon.getFolderBackgroundBounds(mTempIconBounds);
                if (!mTempIconBounds.isEmpty()) {
                    iconCenterOffsetX = mTempIconBounds.exactCenterX();
                    iconCenterOffsetY = mTempIconBounds.exactCenterY();
                    break;
                }
            }
        }

        int lastCol = countX - 1;
        int lastRow = countY - 1;
        float baseX = icons.getLeft() + icons.getTranslationX();
        float baseY = icons.getTop() + icons.getTranslationY();
        float firstCx = baseX + getTranslationXForCell(0, 0) + iconCenterOffsetX;
        float firstCy = baseY + iconCenterOffsetY;
        float lastCx = baseX + getTranslationXForCell(lastCol, lastRow)
                + lastCol * (cellW + mBorderSpace.x) + iconCenterOffsetX;
        float lastCy = baseY + lastRow * (cellH + mBorderSpace.y) + iconCenterOffsetY;

        float minCx = Math.min(firstCx, lastCx);
        float maxCx = Math.max(firstCx, lastCx);
        float minCy = Math.min(firstCy, lastCy);
        float maxCy = Math.max(firstCy, lastCy);

        float minAllowedLeft = mInsets.left + edgeMargin;
        float maxAllowedRight = getWidth() - mInsets.right - edgeMargin;
        float minAllowedTop = 1f;
        float maxAllowedBottom = getHeight() - 1f;

        if (!mHasVerticalHotseat && mQsb.getVisibility() == View.VISIBLE) {
            if (dp.isQsbInline && mQsb.getWidth() > 0) {
                if (Utilities.isRtl(getResources())) {
                    if (mQsb.getLeft() > maxCx) {
                        maxAllowedRight = Math.min(maxAllowedRight, mQsb.getLeft() - qsbGap);
                    }
                } else if (mQsb.getRight() < minCx) {
                    minAllowedLeft = Math.max(minAllowedLeft, mQsb.getRight() + qsbGap);
                }
            } else if (!dp.isQsbInline && mQsb.getHeight() > 0 && mQsb.getTop() > minCy) {
                maxAllowedBottom = Math.min(maxAllowedBottom, mQsb.getTop() - qsbGap);
            }
        }

        float maxPadLeft = (minCx - visibleIconRadius) - minAllowedLeft;
        float maxPadRight = maxAllowedRight - (maxCx + visibleIconRadius);
        float maxPadTop = (minCy - visibleIconRadius) - minAllowedTop;
        float maxPadBottom = maxAllowedBottom - (maxCy + visibleIconRadius);
        float uniformPad = Math.max(
                minPad,
                Math.min(
                        desiredPad,
                        Math.min(
                                Math.min(maxPadLeft, maxPadRight),
                                Math.min(maxPadTop, maxPadBottom))));

        float left = minCx - visibleIconRadius - uniformPad;
        float right = maxCx + visibleIconRadius + uniformPad;
        float top = minCy - visibleIconRadius - uniformPad;
        float bottom = maxCy + visibleIconRadius + uniformPad;
        if (right <= left || bottom <= top) {
            return;
        }

        mDockPillBounds.set(left, top, right, bottom);
        float halfShortSide = Math.min(mDockPillBounds.width(), mDockPillBounds.height()) * 0.5f;
        float radius = computeDockCornerRadius(visibleIconRadius, uniformPad, halfShortSide);
        Arrays.fill(mDockPillRadii, radius);

        boolean drewBlur = false;
        AxBackdropBlurSurface blurSurface = getOrCreateBlurSurface();
        if (blurSurface.isActive()) {
            drewBlur = blurSurface.drawRegion(
                    canvas,
                    mDockPillBlurKey,
                    Math.round(mDockPillBounds.left),
                    Math.round(mDockPillBounds.top),
                    Math.round(mDockPillBounds.right),
                    Math.round(mDockPillBounds.bottom),
                    mDockPillRadii,
                    iconsAlpha);
        }

        if (drewBlur) {
            int tint = AxBlurColors.surfaceEffect0(getContext());
            int tintAlpha = Math.round(Color.alpha(tint) * iconsAlpha);
            mDockPillFillPaint.setColor(ColorUtils.setAlphaComponent(tint, tintAlpha));
        } else {
            int baseColor = getContext().getColor(R.color.materialColorSurfaceContainerHigh);
            mDockPillFillPaint.setColor(
                    ColorUtils.setAlphaComponent(baseColor, Math.round(255 * iconsAlpha)));
        }
        canvas.drawRoundRect(mDockPillBounds, radius, radius, mDockPillFillPaint);

        if (mDockBorderEnabled) {
            float strokeWidth = Math.max(1f, getResources().getDisplayMetrics().density);
            float halfStroke = strokeWidth * 0.5f;
            mDockPillStrokeBounds.set(
                    mDockPillBounds.left + halfStroke,
                    mDockPillBounds.top + halfStroke,
                    mDockPillBounds.right - halfStroke,
                    mDockPillBounds.bottom - halfStroke);
            boolean isNight = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            int outlineBase = isNight ? Color.WHITE : Color.BLACK;
            int outlineAlpha = Math.round((isNight ? (drewBlur ? 56 : 42) : 32) * iconsAlpha);
            mDockPillStrokePaint.setStrokeWidth(strokeWidth);
            mDockPillStrokePaint.setColor(
                    ColorUtils.setAlphaComponent(outlineBase, outlineAlpha));
            float strokeRadius = Math.max(0f, radius - halfStroke);
            canvas.drawRoundRect(
                    mDockPillStrokeBounds, strokeRadius, strokeRadius, mDockPillStrokePaint);
        }
    }

    @Override
    public void setLayerType(int layerType, @Nullable Paint paint) {
        if (layerType == LAYER_TYPE_HARDWARE
                && mDockBackgroundEnabled
                && mActivity.getDeviceProfile().isHotseatEnabled()
                && mBlurSurface != null
                && mBlurSurface.isActive()) {
            super.setLayerType(LAYER_TYPE_NONE, paint);
            return;
        }
        super.setLayerType(layerType, paint);
    }

    private float computeDockCornerRadius(
            float visibleIconRadius, float uniformPad, float halfShortSide) {
        ShapeDelegate folderShape = ThemeManager.INSTANCE.get(getContext()).getFolderShape();
        if (folderShape instanceof ShapeDelegate.Circle) {
            return halfShortSide;
        }
        if (folderShape instanceof ShapeDelegate.RoundedSquare roundedSquare) {
            float ratio = roundedSquare.getRadiusRatio();
            if (ratio <= 0f) {
                return 0f;
            }
            return Math.min(halfShortSide, visibleIconRadius * ratio + uniformPad);
        }
        return Math.min(halfShortSide, visibleIconRadius * 0.44f + uniformPad);
    }

    public void setWorkspace(Workspace<?> w) {
        mWorkspace = w;
        setCellLayoutContainer(w);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        // We allow horizontal workspace scrolling from within the Hotseat. We do this by delegating
        // touch intercept the Workspace, and if it intercepts, delegating touch to the Workspace
        // for the remainder of the this input stream.
        int yThreshold = getMeasuredHeight() - getPaddingBottom();
        if (mWorkspace != null && ev.getY() <= yThreshold) {
            mSendTouchToWorkspace = mWorkspace.onInterceptTouchEvent(ev);
            return mSendTouchToWorkspace;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // See comment in #onInterceptTouchEvent
        if (mSendTouchToWorkspace) {
            final int action = event.getAction();
            switch (action & MotionEvent.ACTION_MASK) {
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    mSendTouchToWorkspace = false;
            }
            return mWorkspace.onTouchEvent(event);
        }
        // Always let touch follow through to Workspace.
        return false;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        DeviceProfile dp = mActivity.getDeviceProfile();
        int qsbWidth = dp.isHotseatQsbEnabled() ? dp.hotseatQsbWidth : 0;
        mQsb.measure(makeMeasureSpec(qsbWidth, MeasureSpec.EXACTLY),
                makeMeasureSpec(dp.getHotseatQsbHeight(), MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);

        int qsbMeasuredWidth = mQsb.getMeasuredWidth();
        int qsbMeasuredHeight = mQsb.getMeasuredHeight();
        if (qsbMeasuredWidth == 0 || qsbMeasuredHeight == 0) {
            mQsb.layout(0, 0, 0, 0);
            return;
        }
        int left;
        DeviceProfile dp = mActivity.getDeviceProfile();
        if (dp.isQsbInline) {
            int qsbSpace = dp.hotseatBorderSpace;
            left = Utilities.isRtl(getResources()) ? r - getPaddingRight() + qsbSpace
                    : l + getPaddingLeft() - qsbMeasuredWidth - qsbSpace;
        } else {
            left = (r - l - qsbMeasuredWidth) / 2;
        }
        int right = left + qsbMeasuredWidth;

        int bottom = b - t - dp.getQsbOffsetY();
        int top = bottom - qsbMeasuredHeight;
        mQsb.layout(left, top, right, bottom);
    }

    /**
     * Sets the alpha value of the specified alpha channel of just our ShortcutAndWidgetContainer.
     */
    public void setIconsAlpha(float alpha, @HotseatQsbAlphaId int channelId) {
        getIconsAlpha(channelId).setValue(alpha);
    }

    /**
     * Sets the alpha value of just our QSB.
     */
    public void setQsbAlpha(float alpha, @HotseatQsbAlphaId int channelId) {
        getQsbAlpha(channelId).setValue(alpha);
    }

    /** Returns the alpha channel for ShortcutAndWidgetContainer */
    public MultiProperty getIconsAlpha(@HotseatQsbAlphaId int channelId) {
        return mIconsAlphaChannels.get(channelId);
    }

    /** Returns the alpha channel for Qsb */
    public MultiProperty getQsbAlpha(@HotseatQsbAlphaId int channelId) {
        return mQsbAlphaChannels.get(channelId);
    }

    /**
     * Returns the QSB inside hotseat
     */
    public View getQsb() {
        return mQsb;
    }

    @Nullable
    @Override
    public View mapOverItems(ItemOperator op) {
        if (mQsb != null
                && mQsb.getTag() instanceof ItemInfo info
                && op.evaluate(info, mQsb)) {
            return mQsb;
        }
        return super.mapOverItems(op);
    }

    /** Dumps the Hotseat internal state */
    public void dump(String prefix, PrintWriter writer) {
        writer.println(prefix + "Hotseat:");
        mIconsAlphaChannels.dump(
                prefix + "\t",
                writer,
                "mIconsAlphaChannels",
                "ALPHA_CHANNEL_TASKBAR_ALIGNMENT",
                "ALPHA_CHANNEL_PREVIEW_RENDERER",
                "ALPHA_CHANNEL_TASKBAR_STASH",
                "ALPHA_CHANNEL_ASSISTANT_VISIBILITY",
                "ALPHA_CHANNEL_DOCK_VISIBILITY");
        mQsbAlphaChannels.dump(
                prefix + "\t",
                writer,
                "mQsbAlphaChannels",
                "ALPHA_CHANNEL_TASKBAR_ALIGNMENT",
                "ALPHA_CHANNEL_PREVIEW_RENDERER",
                "ALPHA_CHANNEL_TASKBAR_STASH",
                "ALPHA_CHANNEL_ASSISTANT_VISIBILITY",
                "ALPHA_CHANNEL_DOCK_VISIBILITY"
        );
    }

}
