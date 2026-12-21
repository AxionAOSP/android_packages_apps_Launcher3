/*
 * Copyright (C) 2017 The Android Open Source Project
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

package com.android.launcher3.folder;

import static com.android.app.animation.Interpolators.ACCELERATE_DECELERATE;
import static com.android.app.animation.Interpolators.EMPHASIZED_DECELERATE;
import static com.android.launcher3.folder.ClippedFolderIconLayoutRule.ICON_OVERLAP_FACTOR;
import static com.android.launcher3.icons.GraphicsUtils.setColorAlphaBound;
import static com.android.launcher3.icons.IconNormalizer.ICON_VISIBLE_AREA_FACTOR;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.RectEvaluator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Region;
import android.graphics.Shader;
import android.util.Property;
import android.view.View;
import android.view.animation.Interpolator;

import androidx.annotation.VisibleForTesting;

import com.android.axion.blur.AxBlurColors;
import com.android.launcher3.CellLayout;
import com.android.launcher3.DeviceProfile;
import com.android.launcher3.Flags;
import com.android.launcher3.LauncherPrefsExt;
import com.android.launcher3.R;
import com.android.launcher3.widget.RoundedCornerEnforcement;
import com.android.launcher3.celllayout.DelegatedCellDrawing;
import com.android.launcher3.graphics.ShapeDelegate;
import com.android.launcher3.graphics.ThemeManager;
import com.android.launcher3.views.ActivityContext;

/**
 * This object represents a FolderIcon preview background. It stores drawing / measurement
 * information, handles drawing, and animation (accept state <--> rest state).
 */
public class PreviewBackground extends DelegatedCellDrawing {

    private static final boolean DRAW_SHADOW = false;
    private static final boolean DRAW_STROKE = false;

    @VisibleForTesting protected static final int CONSUMPTION_ANIMATION_DURATION = 100;

    @VisibleForTesting protected static final float HOVER_SCALE = 1.1f;
    @VisibleForTesting protected static final int HOVER_ANIMATION_DURATION = 300;

    private final Context mContext;
    private final PorterDuffXfermode mShadowPorterDuffXfermode
            = new PorterDuffXfermode(PorterDuff.Mode.DST_OUT);
    private RadialGradient mShadowShader = null;

    private final Matrix mShaderMatrix = new Matrix();
    private final Path mPath = new Path();
    private final Rect mBackgroundBounds = new Rect();
    private final Rect mTargetBackgroundBounds = new Rect();
    private final RectF mScaledBackgroundBounds = new RectF();
    private final RectF mStrokeBoundsF = new RectF();

    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    float mScale = 1f;
    private int mBgColor;
    private int mStrokeColor;
    private float mStrokeWidth;
    private int mStrokeAlpha = MAX_BG_OPACITY;
    private int mShadowAlpha = 255;
    private View mInvalidateDelegate;

    int previewSize;
    private int mSpanX = 1;
    private int mSpanY = 1;
    private boolean mIsWorkspace = false;

    private CellLayout mDrawingDelegate;

    // When the PreviewBackground is drawn under an icon (for creating a folder) the border
    // should not occlude the icon
    public boolean isClipping = true;

    // Drawing / animation configurations
    @VisibleForTesting protected static final float ACCEPT_SCALE_FACTOR = 1.20f;

    // Expressed on a scale from 0 to 255.
    private static final int BG_OPACITY = 255;
    private static final int MAX_BG_OPACITY = 255;
    private static final int SHADOW_OPACITY = 40;

    @VisibleForTesting protected ValueAnimator mScaleAnimator;
    private ObjectAnimator mStrokeAlphaAnimator;
    private ObjectAnimator mShadowAnimator;
    private ValueAnimator mBoundsAnimator;

    @VisibleForTesting protected boolean mIsAccepting;
    @VisibleForTesting protected boolean mIsHovered;
    @VisibleForTesting protected boolean mIsHoveredOrAnimating;

    private static final Property<PreviewBackground, Integer> STROKE_ALPHA =
            new Property<PreviewBackground, Integer>(Integer.class, "strokeAlpha") {
                @Override
                public Integer get(PreviewBackground previewBackground) {
                    return previewBackground.mStrokeAlpha;
                }

                @Override
                public void set(PreviewBackground previewBackground, Integer alpha) {
                    previewBackground.mStrokeAlpha = alpha;
                    previewBackground.invalidate();
                }
            };

    private static final Property<PreviewBackground, Integer> SHADOW_ALPHA =
            new Property<PreviewBackground, Integer>(Integer.class, "shadowAlpha") {
                @Override
                public Integer get(PreviewBackground previewBackground) {
                    return previewBackground.mShadowAlpha;
                }

                @Override
                public void set(PreviewBackground previewBackground, Integer alpha) {
                    previewBackground.mShadowAlpha = alpha;
                    previewBackground.invalidate();
                }
            };

    static void calculateBackgroundBounds(
            DeviceProfile grid,
            int availableSpaceX,
            int availableSpaceY,
            int topPadding,
            int spanX,
            int spanY,
            int labelHeight,
            boolean isWorkspace,
            Rect outBounds) {
        calculateBackgroundBounds(
                grid,
                availableSpaceX,
                availableSpaceY,
                topPadding,
                spanX,
                spanY,
                labelHeight,
                isWorkspace,
                false,
                outBounds);
    }

    static void calculateBackgroundBounds(
            DeviceProfile grid,
            int availableSpaceX,
            int availableSpaceY,
            int topPadding,
            int spanX,
            int spanY,
            int labelHeight,
            boolean isWorkspace,
            boolean isAllApps,
            Rect outBounds) {
        int previewSize = grid.folderIconSizePx;

        int backgroundWidth;
        int backgroundHeight;
        int backgroundLeft;
        int backgroundTop;

        if (isAllApps) {
            int allAppsIconSize = grid.getAllAppsProfile().getIconSizePx();
            previewSize = Math.round(allAppsIconSize * ICON_VISIBLE_AREA_FACTOR);
            backgroundWidth = previewSize;
            backgroundHeight = previewSize;
            backgroundLeft = (availableSpaceX - backgroundWidth) / 2;
            int cellContentHeight = (labelHeight > 0)
                    ? (allAppsIconSize + labelHeight)
                    : allAppsIconSize;
            int iconBoxTop = Math.max(0, (availableSpaceY - cellContentHeight) / 2);
            backgroundTop = iconBoxTop + (allAppsIconSize - previewSize) / 2;
        } else if (!isWorkspace) {
            backgroundWidth = previewSize;
            backgroundHeight = previewSize;
            backgroundLeft = (availableSpaceX - backgroundWidth) / 2;
            int totalHeight = (labelHeight > 0) ? (previewSize + labelHeight) : previewSize;
            backgroundTop = Math.max(0, (availableSpaceY - totalHeight) / 2);
        } else {
            int iconSize = grid.getWorkspaceIconProfile().getIconSizePx();
            int cellWidth = grid.getWorkspaceIconProfile().getCellSize().x;
            int cellHeight = grid.getWorkspaceIconProfile().getCellSize().y;
            int cHeight = grid.getWorkspaceIconProfile().getCellHeightPx();

            boolean hasLabel = labelHeight > 0;

            int iconTopInCell = hasLabel
                    ? (grid.getWorkspaceIconProfile().getCellYPaddingPx() >= 0
                            ? grid.getWorkspaceIconProfile().getCellYPaddingPx()
                            : Math.max(0, (cellHeight - cHeight) / 2))
                    : Math.max(0, (cellHeight - iconSize) / 2);

            int iconBottomPaddingInCell = Math.max(0, cellHeight - iconTopInCell - iconSize);
            int iconLeftInCell = Math.max(0, (cellWidth - iconSize) / 2);

            int borderX = grid.getWorkspaceIconProfile().getCellLayoutBorderSpacePx().x;
            int cardSize = cellWidth + borderX + iconSize;

            if (spanX == 1 && spanY == 1) {
                backgroundWidth = iconSize;
                backgroundHeight = iconSize;
                backgroundLeft = iconLeftInCell;
                backgroundTop = iconTopInCell;
            } else if (spanX == 2 && spanY == 1) {
                backgroundWidth = Math.max(iconSize, availableSpaceX - 2 * iconLeftInCell);
                backgroundHeight = iconSize;
                backgroundLeft = iconLeftInCell;
                backgroundTop = iconTopInCell;
            } else if (spanX == 1 && spanY == 2) {
                backgroundWidth = iconSize;
                backgroundHeight = cardSize;
                backgroundLeft = iconLeftInCell;
                backgroundTop = hasLabel
                        ? iconTopInCell
                        : Math.max(0, (availableSpaceY - backgroundHeight) / 2);
            } else if (spanX == 2 && spanY == 2) {
                backgroundWidth = Math.max(iconSize, availableSpaceX - 2 * iconLeftInCell);
                backgroundHeight = backgroundWidth;
                backgroundLeft = iconLeftInCell;
                backgroundTop = hasLabel
                        ? iconTopInCell
                        : Math.max(0, (availableSpaceY - backgroundHeight) / 2);
            } else {
                backgroundLeft = iconLeftInCell;
                backgroundWidth = Math.max(iconSize, availableSpaceX - 2 * iconLeftInCell);
                backgroundHeight = Math.max(iconSize, availableSpaceY - (hasLabel ? (iconTopInCell + iconBottomPaddingInCell) : 2 * iconTopInCell));
                backgroundTop = hasLabel
                        ? iconTopInCell
                        : Math.max(0, (availableSpaceY - backgroundHeight) / 2);
            }
        }

        outBounds.set(
            backgroundLeft,
            backgroundTop,
            backgroundLeft + backgroundWidth,
            backgroundTop + backgroundHeight);
    }

    public PreviewBackground(Context context) {
        mContext = context;
    }

    /**
     * Draws folder background under cell layout
     */
    @Override
    public void drawUnderItem(Canvas canvas) {
        drawBackground(canvas);
        if (!isClipping) {
            drawBackgroundStroke(canvas);
        }
    }

    /**
     * Draws folder background on cell layout
     */
    @Override
    public void drawOverItem(Canvas canvas) {
        if (isClipping) {
            drawBackgroundStroke(canvas);
        }
    }

    public void setup(Context context, ActivityContext activity, View invalidateDelegate,
            int availableSpaceX, int availableSpaceY, int topPadding, int spanX, int spanY) {
        mInvalidateDelegate = invalidateDelegate;
        mSpanX = spanX;
        mSpanY = spanY;

        TypedArray ta = context.getTheme().obtainStyledAttributes(R.styleable.FolderIconPreview);
        mStrokeColor = ta.getColor(R.styleable.FolderIconPreview_folderIconBorderColor, 0);
        mBgColor = ta.getColor(R.styleable.FolderIconPreview_folderPreviewColor, 0);
        ta.recycle();

        DeviceProfile grid = activity.getDeviceProfile();
        boolean isAllApps = (invalidateDelegate instanceof FolderIcon folderIcon)
                && AxFolderExt.isAllAppsFolder(folderIcon.mInfo);
        previewSize = isAllApps
                ? Math.round(grid.getAllAppsProfile().getIconSizePx() * ICON_VISIBLE_AREA_FACTOR)
                : grid.folderIconSizePx;

        boolean isWorkspace = (invalidateDelegate instanceof FolderIcon folderIcon)
                && folderIcon.usesWorkspacePreviewLayout();
        mIsWorkspace = isWorkspace;

        int labelHeight = (invalidateDelegate instanceof FolderIcon folderIcon)
                ? folderIcon.getFolderLabelHeight() : 0;

        calculateBackgroundBounds(
            grid,
            availableSpaceX,
            availableSpaceY,
            topPadding,
            spanX,
            spanY,
            labelHeight,
            isWorkspace,
            isAllApps,
            mBackgroundBounds);
        mTargetBackgroundBounds.set(mBackgroundBounds);

        // Stroke width is 1dp
        mStrokeWidth = context.getResources().getDisplayMetrics().density;

        if (DRAW_SHADOW) {
            float radius = getScaledRadius();
            float shadowRadius = radius + mStrokeWidth;
            int shadowColor = Color.argb(SHADOW_OPACITY, 0, 0, 0);
            mShadowShader = new RadialGradient(0, 0, 1,
                    new int[]{shadowColor, Color.TRANSPARENT},
                    new float[]{radius / shadowRadius, 1},
                    Shader.TileMode.CLAMP);
        }

        invalidate();
    }

    void getBounds(Rect outBounds) {
        outBounds.set(mBackgroundBounds);
    }

    void getTargetBounds(Rect outBounds) {
        outBounds.set(mTargetBackgroundBounds);
    }

    int getTargetPreviewLeft() {
        return mTargetBackgroundBounds.centerX() - previewSize / 2;
    }

    int getTargetPreviewTop() {
        return mTargetBackgroundBounds.centerY() - previewSize / 2;
    }

    void animateBoundsFrom(Rect startBounds, long duration) {
        if (mBoundsAnimator != null) {
            mBoundsAnimator.cancel();
        }

        Rect endBounds = new Rect(mBackgroundBounds);
        if (startBounds.equals(endBounds)) return;

        ValueAnimator animator = ValueAnimator.ofObject(
                new RectEvaluator(new Rect()),
                new Rect(startBounds),
                endBounds);
        mBoundsAnimator = animator;
        mBackgroundBounds.set(startBounds);

        animator.addUpdateListener(animation -> {
            mBackgroundBounds.set(
                    (Rect) animation.getAnimatedValue());
            if (mInvalidateDelegate instanceof FolderIcon folderIcon) {
                folderIcon.layoutFolderName();
            }
            invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (mBoundsAnimator == animation) {
                    mBoundsAnimator = null;
                }
            }
        });
        animator.setDuration(duration);
        animator.start();
    }

    void getScaledBounds(RectF outBounds) {
        outBounds.set(getBoundsAtScale(mScale));
    }

    private RectF getBoundsAtScale(float scale) {
        float centerX = mBackgroundBounds.exactCenterX();
        float centerY = mBackgroundBounds.exactCenterY();
        float halfWidth = mBackgroundBounds.width() * scale / 2f;
        float halfHeight = mBackgroundBounds.height() * scale / 2f;

        mScaledBackgroundBounds.set(
            centerX - halfWidth,
            centerY - halfHeight,
            centerX + halfWidth,
            centerY + halfHeight);

        return mScaledBackgroundBounds;
    }

    public int getRadius() {
        return Math.min(mBackgroundBounds.width(), mBackgroundBounds.height()) / 2;
    }

    int getScaledRadius() {
        return (int) (mScale * getRadius());
    }

    int getOffsetX() {
        return mBackgroundBounds.left - (getScaledRadius() - getRadius());
    }

    int getOffsetY() {
        return mBackgroundBounds.top - (getScaledRadius() - getRadius());
    }

    int getPreviewLeft() {
        return mBackgroundBounds.centerX() - previewSize / 2;
    }

    int getPreviewTop() {
        return mBackgroundBounds.centerY() - previewSize / 2;
    }

    /**
     * Returns the progress of the scale animation to accept state, where 0 means the scale is at
     * 1f and 1 means the scale is at ACCEPT_SCALE_FACTOR. Returns 0 when scaled due to hover.
     */
    float getAcceptScaleProgress() {
        return mIsHoveredOrAnimating ? 0 : (mScale - 1f) / (ACCEPT_SCALE_FACTOR - 1f);
    }

    void invalidate() {
        if (mInvalidateDelegate != null) {
            mInvalidateDelegate.invalidate();
        }

        if (mDrawingDelegate != null) {
            mDrawingDelegate.invalidate();
        }
    }

    void setInvalidateDelegate(View invalidateDelegate) {
        mInvalidateDelegate = invalidateDelegate;
        invalidate();
    }

    public int getBgColor() {
        return mBgColor;
    }

    boolean isBoundsAnimating() {
        return mBoundsAnimator != null;
    }

    public void drawBackground(Canvas canvas) {
        drawBackground(canvas, getBgColor());
    }

    public void drawBackground(Canvas canvas, int colorOverride) {
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(colorOverride);

        RectF bounds = getBoundsAtScale(mScale);
        drawShapeInBounds(canvas, bounds, mScale, mPaint);
        drawShadow(canvas);
    }

    private boolean isMultiSpan() {
        return mSpanX > 1 || mSpanY > 1;
    }

    private ShapeDelegate getShape() {
        return ThemeManager.INSTANCE.get(mContext).getFolderShape();
    }

    private float getCornerRadius(
            ShapeDelegate shape,
            RectF bounds,
            float scale) {
        if (isMultiSpan()) {
            float widgetRadius = RoundedCornerEnforcement.computeEnforcedRadius(mContext);
            if (widgetRadius <= 0) {
                float density = mContext.getResources().getDisplayMetrics().density;
                widgetRadius = 24f * density;
            }
            return Math.min(widgetRadius * scale, Math.min(bounds.width(), bounds.height()) / 2f);
        }

        if (shape instanceof ShapeDelegate.Circle) {
            return Math.min(bounds.width(), bounds.height()) / 2f;
        }

        if (shape instanceof ShapeDelegate.RoundedSquare roundedSquare) {
            float fixedRadius =
                    bounds.width() / 2f * roundedSquare.getRadiusRatio() * scale;
            return Math.min(
                    fixedRadius,
                    Math.min(bounds.width(), bounds.height()) / 2f);
        }

        float defaultAdaptiveRadius = previewSize / 2f * 0.44f * scale;
        return Math.min(
                defaultAdaptiveRadius,
                Math.min(bounds.width(), bounds.height()) / 2f);
    }

    private void drawShapeInBounds(
            Canvas canvas,
            RectF bounds,
            float scale,
            Paint paint) {
        if (isMultiSpan()) {
            float radius = getCornerRadius(getShape(), bounds, scale);
            canvas.drawRoundRect(bounds, radius, radius, paint);
            return;
        }
        getShape().drawShapeInBounds(canvas, bounds, paint);
    }

    private void addShapeToPathInBounds(
            Path path,
            RectF bounds,
            float scale) {
        if (isMultiSpan()) {
            float radius = getCornerRadius(getShape(), bounds, scale);
            path.addRoundRect(bounds, radius, radius, Path.Direction.CW);
            return;
        }
        getShape().addToPathInBounds(path, bounds);
    }

    float getDrawnCornerRadius() {
        return getCornerRadius(
                getShape(),
                getBoundsAtScale(mScale),
                mScale);
    }

    public void drawShadow(Canvas canvas) {
        if (!DRAW_SHADOW) {
            return;
        }
        if (mShadowShader == null) {
            return;
        }

        float radius = getScaledRadius();
        float shadowRadius = radius + mStrokeWidth;
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(Color.BLACK);
        int offsetX = getOffsetX();
        int offsetY = getOffsetY();
        final int saveCount;
        if (canvas.isHardwareAccelerated()) {
            saveCount = canvas.saveLayer(offsetX - mStrokeWidth, offsetY,
                    offsetX + radius + shadowRadius, offsetY + shadowRadius + shadowRadius, null);

        } else {
            saveCount = canvas.save();
            canvas.clipPath(getClipPath(), Region.Op.DIFFERENCE);
        }

        mShaderMatrix.setScale(shadowRadius, shadowRadius);
        mShaderMatrix.postTranslate(radius + offsetX, shadowRadius + offsetY);
        mShadowShader.setLocalMatrix(mShaderMatrix);
        mPaint.setAlpha(mShadowAlpha);
        mPaint.setShader(mShadowShader);
        canvas.drawPaint(mPaint);
        mPaint.setAlpha(255);
        mPaint.setShader(null);
        if (canvas.isHardwareAccelerated()) {
            mPaint.setXfermode(mShadowPorterDuffXfermode);
            getShape().drawShape(canvas, offsetX, offsetY, radius, mPaint);
            mPaint.setXfermode(null);
        }

        canvas.restoreToCount(saveCount);
    }

    public void fadeInBackgroundShadow() {
        if (!DRAW_SHADOW) {
            return;
        }
        if (mShadowAnimator != null) {
            mShadowAnimator.cancel();
        }
        mShadowAnimator = ObjectAnimator
                .ofInt(this, SHADOW_ALPHA, 0, 255)
                .setDuration(100);
        mShadowAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                mShadowAnimator = null;
            }
        });
        mShadowAnimator.start();
    }

    public void animateBackgroundStroke() {
        if (!DRAW_STROKE) {
            return;
        }

        if (mStrokeAlphaAnimator != null) {
            mStrokeAlphaAnimator.cancel();
        }
        mStrokeAlphaAnimator = ObjectAnimator
                .ofInt(this, STROKE_ALPHA, MAX_BG_OPACITY / 2, MAX_BG_OPACITY)
                .setDuration(100);
        mStrokeAlphaAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                mStrokeAlphaAnimator = null;
            }
        });
        mStrokeAlphaAnimator.start();
    }

    public void drawBackgroundStroke(Canvas canvas) {
        if (!DRAW_STROKE) {
            return;
        }
        mPaint.setColor(setColorAlphaBound(mStrokeColor, mStrokeAlpha));
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(mStrokeWidth);

        mStrokeBoundsF.set(getBoundsAtScale(mScale));
        mStrokeBoundsF.inset(1f, 1f);
        drawShapeInBounds(canvas, mStrokeBoundsF, mScale, mPaint);
    }

    /**
     * Draws the leave-behind shape on the given canvas and in the given color.
     */
    public void drawLeaveBehind(Canvas canvas, int color) {
        mPaint.setStyle(Paint.Style.FILL);
        mPaint.setColor(color);

        RectF bounds = getBoundsAtScale(0.5f);
        drawShapeInBounds(canvas, bounds, 0.5f, mPaint);
    }

    public Path getClipPath() {
        mPath.reset();
        float scale = mScale;

        if (!Flags.enableLauncherIconShapes()) {
            scale *= ICON_OVERLAP_FACTOR;
        }

        RectF bounds = getBoundsAtScale(scale);
        addShapeToPathInBounds(mPath, bounds, scale);
        return mPath;
    }

    public void getDrawnShapePath(Path out) {
        out.reset();
        addShapeToPathInBounds(out, getBoundsAtScale(mScale), mScale);
    }

    private void delegateDrawing(CellLayout delegate, int cellX, int cellY) {
        if (mDrawingDelegate != delegate) {
            delegate.addDelegatedCellDrawing(this);
        }

        mDrawingDelegate = delegate;
        mDelegateCellX = cellX;
        mDelegateCellY = cellY;

        invalidate();
    }

    private void clearDrawingDelegate() {
        if (mDrawingDelegate != null) {
            mDrawingDelegate.removeDelegatedCellDrawing(this);
        }

        mDrawingDelegate = null;
        isClipping = false;
        invalidate();
    }

    boolean drawingDelegated() {
        return mDrawingDelegate != null;
    }

    protected void animateScale(boolean isAccepting, boolean isHovered) {
        if (mScaleAnimator != null) {
            mScaleAnimator.cancel();
        }

        final float startScale = mScale;
        final float endScale = isAccepting ? ACCEPT_SCALE_FACTOR : (isHovered ? HOVER_SCALE : 1f);
        Interpolator interpolator =
                isAccepting != mIsAccepting ? ACCELERATE_DECELERATE : EMPHASIZED_DECELERATE;
        int duration = isAccepting != mIsAccepting ? CONSUMPTION_ANIMATION_DURATION
                : HOVER_ANIMATION_DURATION;
        mIsAccepting = isAccepting;
        mIsHovered = isHovered;
        if (startScale == endScale) {
            if (!mIsAccepting) {
                clearDrawingDelegate();
            }
            mIsHoveredOrAnimating = mIsHovered;
            return;
        }


        mScaleAnimator = ValueAnimator.ofFloat(0f, 1.0f);
        mScaleAnimator.addUpdateListener(animation -> {
            float prog = animation.getAnimatedFraction();
            mScale = prog * endScale + (1 - prog) * startScale;
            invalidate();
        });
        mScaleAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationStart(Animator animation) {
                if (mIsHovered) {
                    mIsHoveredOrAnimating = true;
                }
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!mIsAccepting) {
                    clearDrawingDelegate();
                }
                mIsHoveredOrAnimating = mIsHovered;
                mScaleAnimator = null;
            }
        });
        mScaleAnimator.setInterpolator(interpolator);
        mScaleAnimator.setDuration(duration);
        mScaleAnimator.start();
    }

    public void animateToAccept(CellLayout cl, int cellX, int cellY) {
        delegateDrawing(cl, cellX, cellY);
        animateScale(/* isAccepting= */ true, mIsHovered);
    }

    public void animateToRest() {
        animateScale(/* isAccepting= */ false, mIsHovered);
    }

    public float getStrokeWidth() {
        return mStrokeWidth;
    }

    protected void setHovered(boolean hovered) {
        animateScale(mIsAccepting, /* isHovered= */ hovered);
    }
}
