package com.example.japanese_vocabulary_learning_app.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.japanese_vocabulary_learning_app.R;
import com.example.japanese_vocabulary_learning_app.model.VocabShooterRound;
import com.example.japanese_vocabulary_learning_app.model.Vocabulary;
import com.example.japanese_vocabulary_learning_app.util.VocabShooterEngine;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// Sân chơi đơn giản: 4 khung đáp án ở trên, nhân vật ở thanh dưới và bắn tia lên trên.
public class VocabShooterCanvasView extends View {
    public interface OnTargetHitListener {
        void onTargetHit(int optionIndex);
    }

    private static final int OPTION_COUNT = VocabShooterEngine.OPTION_COUNT;
    private static final String[] OPTION_LABELS = {"A", "B", "C", "D"};
    private static final long FRAME_DELAY_MS = 16L;

    private static class Beam {
        float x;
        float y;
    }

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint aimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF[] targetRects = new RectF[OPTION_COUNT];
    private final boolean[] wrongFlags = new boolean[OPTION_COUNT];
    private final RectF tempRect = new RectF();
    private final List<Beam> beams = new ArrayList<>();

    private int colorSurface;
    private int colorBorder;
    private int colorPrimary;
    private int colorPrimaryDark;
    private int colorSelected;
    private int colorText;
    private int colorTextSecondary;
    private int colorOnPrimary;
    private int colorSuccess;
    private int colorError;
    private int colorCorrectBg;
    private int colorWrongBg;

    private VocabShooterRound currentRound;
    private OnTargetHitListener hitListener;
    private boolean gameplayActive;
    private boolean inputLocked;
    private int correctHighlightIndex = -1;

    private float characterX;
    private float touchDownX;
    private float touchDownY;
    private boolean isDragging;

    private final Runnable gameLoop = new Runnable() {
        @Override
        public void run() {
            if (!beams.isEmpty()) {
                updateBeams();
                invalidate();
                postDelayed(this, FRAME_DELAY_MS);
            }
        }
    };

    public VocabShooterCanvasView(Context context) {
        super(context);
        init(context);
    }

    public VocabShooterCanvasView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public VocabShooterCanvasView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        colorSurface = ContextCompat.getColor(context, R.color.kotoba_surface);
        colorBorder = ContextCompat.getColor(context, R.color.kotoba_border);
        colorPrimary = ContextCompat.getColor(context, R.color.kotoba_primary);
        colorPrimaryDark = ContextCompat.getColor(context, R.color.kotoba_primary_dark);
        colorSelected = ContextCompat.getColor(context, R.color.kotoba_selected);
        colorText = ContextCompat.getColor(context, R.color.kotoba_text);
        colorTextSecondary = ContextCompat.getColor(context, R.color.kotoba_text_secondary);
        colorOnPrimary = ContextCompat.getColor(context, R.color.kotoba_on_primary);
        colorSuccess = ContextCompat.getColor(context, R.color.kotoba_success);
        colorError = ContextCompat.getColor(context, R.color.kotoba_error);
        colorCorrectBg = ContextCompat.getColor(context, R.color.kotoba_quiz_feedback_correct);
        colorWrongBg = ContextCompat.getColor(context, R.color.kotoba_quiz_feedback_wrong);

        fillPaint.setStyle(Paint.Style.FILL);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(dp(1.5f));

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);

        subTextPaint.setTextAlign(Paint.Align.CENTER);
        subTextPaint.setColor(colorTextSecondary);
        subTextPaint.setTextSize(sp(11f));

        aimPaint.setStyle(Paint.Style.STROKE);
        aimPaint.setStrokeWidth(dp(2f));
        aimPaint.setColor(colorPrimary);
        aimPaint.setAlpha(120);
        aimPaint.setPathEffect(new DashPathEffect(new float[]{dp(6f), dp(6f)}, 0f));

        for (int i = 0; i < OPTION_COUNT; i++) {
            targetRects[i] = new RectF();
        }
    }

    public void setOnTargetHitListener(@Nullable OnTargetHitListener listener) {
        this.hitListener = listener;
    }

    public void setRound(@Nullable VocabShooterRound round) {
        this.currentRound = round;
        this.inputLocked = false;
        this.correctHighlightIndex = -1;
        this.beams.clear();
        for (int i = 0; i < OPTION_COUNT; i++) {
            wrongFlags[i] = false;
        }
        invalidate();
    }

    public void setGameplayActive(boolean active) {
        this.gameplayActive = active;
        if (!active) {
            removeCallbacks(gameLoop);
        }
        invalidate();
    }

    public void moveLeft() {
        moveBy(-1);
    }

    public void moveRight() {
        moveBy(1);
    }

    private void moveBy(int direction) {
        if (!gameplayActive || getWidth() <= 0) {
            return;
        }
        float step = getWidth() / 4f;
        characterX = clampX(characterX + direction * step);
        invalidate();
    }

    public void fireBeam() {
        if (!gameplayActive || inputLocked || getHeight() <= 0) {
            return;
        }
        Beam beam = new Beam();
        beam.x = characterX;
        beam.y = getCannonTipY();
        beams.add(beam);

        removeCallbacks(gameLoop);
        post(gameLoop);
        invalidate();
    }

    public void markCorrect(int optionIndex) {
        if (optionIndex < 0 || optionIndex >= OPTION_COUNT) {
            return;
        }
        inputLocked = true;
        correctHighlightIndex = optionIndex;
        beams.clear();
        invalidate();
    }

    public void markWrong(int optionIndex) {
        if (optionIndex < 0 || optionIndex >= OPTION_COUNT) {
            return;
        }
        wrongFlags[optionIndex] = true;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w <= 0 || h <= 0) {
            return;
        }
        characterX = oldw <= 0 ? w / 2f : clampX((characterX / oldw) * w);
        layoutTargetBoxes(w, h);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(gameLoop);
        super.onDetachedFromWindow();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!gameplayActive || getWidth() <= 0) {
            return super.onTouchEvent(event);
        }
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                touchDownX = x;
                touchDownY = y;
                isDragging = false;
                int tappedBox = findBoxAt(x, y);
                if (tappedBox >= 0) {
                    characterX = clampX(targetRects[tappedBox].centerX());
                    fireBeam();
                } else {
                    characterX = clampX(x);
                    invalidate();
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                if (Math.hypot(x - touchDownX, y - touchDownY) > dp(8f)) {
                    isDragging = true;
                }
                characterX = clampX(x);
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
                if (!isDragging && findBoxAt(touchDownX, touchDownY) < 0) {
                    fireBeam();
                }
                performClick();
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        if (getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        drawAimLine(canvas);
        drawTargetBoxes(canvas);
        drawBeams(canvas);
        drawTrackAndCharacter(canvas);
    }

    private void layoutTargetBoxes(int width, int height) {
        float padding = dp(8f);
        float gap = dp(6f);
        float boxWidth = (width - 2f * padding - (OPTION_COUNT - 1) * gap) / OPTION_COUNT;
        float boxHeight = Math.min(dp(110f), Math.max(dp(88f), height * 0.27f));
        float top = dp(18f);

        for (int i = 0; i < OPTION_COUNT; i++) {
            float left = padding + i * (boxWidth + gap);
            targetRects[i].set(left, top, left + boxWidth, top + boxHeight);
        }
    }

    private void updateBeams() {
        float beamStep = dp(18f);
        Iterator<Beam> iterator = beams.iterator();
        while (iterator.hasNext()) {
            Beam beam = iterator.next();
            beam.y -= beamStep;
            if (beam.y < 0f) {
                iterator.remove();
                continue;
            }
            int hitIndex = findBoxAt(beam.x, beam.y);
            if (hitIndex >= 0 && !inputLocked && currentRound != null) {
                iterator.remove();
                if (hitListener != null) {
                    hitListener.onTargetHit(hitIndex);
                }
                break;
            }
        }
    }

    private void drawAimLine(Canvas canvas) {
        if (!gameplayActive) {
            return;
        }
        int aimedIndex = findAimedBox();
        float topY = aimedIndex >= 0 ? targetRects[aimedIndex].bottom + dp(4f) : dp(18f);
        canvas.drawLine(characterX, getCannonTipY() - dp(4f), characterX, topY, aimPaint);
    }

    private void drawTargetBoxes(Canvas canvas) {
        if (currentRound == null) {
            return;
        }
        List<Vocabulary> options = currentRound.getOptions();
        int aimedIndex = gameplayActive ? findAimedBox() : -1;
        float radius = dp(12f);

        for (int i = 0; i < Math.min(OPTION_COUNT, options.size()); i++) {
            RectF rect = targetRects[i];
            Vocabulary word = options.get(i);
            boolean isCorrect = correctHighlightIndex == i;
            boolean isWrong = wrongFlags[i];
            boolean isAimed = aimedIndex == i && !isWrong && !inputLocked;

            int bgColor = colorSurface;
            int borderColor = colorBorder;
            float strokeWidth = dp(1.5f);
            if (isCorrect) {
                bgColor = colorCorrectBg;
                borderColor = colorSuccess;
                strokeWidth = dp(2.5f);
            } else if (isWrong) {
                bgColor = colorWrongBg;
                borderColor = colorError;
                strokeWidth = dp(2f);
            } else if (isAimed) {
                borderColor = colorPrimaryDark;
                strokeWidth = dp(2.2f);
            }

            fillPaint.setColor(bgColor);
            canvas.drawRoundRect(rect, radius, radius, fillPaint);
            strokePaint.setColor(borderColor);
            strokePaint.setStrokeWidth(strokeWidth);
            canvas.drawRoundRect(rect, radius, radius, strokePaint);

            // Nhãn A / B / C / D hoặc dấu ✓ / ✕ ở góc trên trái khung.
            float badgeCx = rect.left + dp(14f);
            float badgeCy = rect.top + dp(14f);
            fillPaint.setColor(isCorrect ? colorSuccess : (isWrong ? colorError : colorSelected));
            canvas.drawCircle(badgeCx, badgeCy, dp(9f), fillPaint);

            textPaint.setTextSize(sp(10.5f));
            textPaint.setColor(isCorrect || isWrong ? colorOnPrimary : colorPrimaryDark);
            String badgeLabel = isCorrect ? "✓" : (isWrong ? "✕" : OPTION_LABELS[i]);
            canvas.drawText(badgeLabel, badgeCx, badgeCy + dp(4f), textPaint);

            // Vẽ từ tiếng Nhật và Hiragana bên trong khung, tự thu nhỏ chữ nếu từ dài.
            String japanese = VocabShooterEngine.displayJapanese(word);
            String hiragana = word.getHiragana() == null ? "" : word.getHiragana().trim();
            boolean hasSub = !hiragana.isEmpty() && !hiragana.equals(japanese);

            float maxTextWidth = rect.width() - dp(12f);
            textPaint.setColor(isWrong ? colorTextSecondary : colorText);
            drawFittedText(canvas, japanese, rect.centerX(),
                    hasSub ? rect.centerY() + dp(6f) : rect.centerY() + dp(12f),
                    maxTextWidth, sp(17f), sp(11f), textPaint);

            if (hasSub) {
                drawFittedText(canvas, hiragana, rect.centerX(), rect.bottom - dp(14f),
                        maxTextWidth, sp(11f), sp(9f), subTextPaint);
            }
        }
    }

    private void drawFittedText(Canvas canvas,
                                String text,
                                float centerX,
                                float baselineY,
                                float maxWidth,
                                float startSizePx,
                                float minSizePx,
                                Paint paint) {
        float size = startSizePx;
        paint.setTextSize(size);
        while (size > minSizePx && paint.measureText(text) > maxWidth) {
            size -= dp(1f);
            paint.setTextSize(size);
        }
        canvas.drawText(text, centerX, baselineY, paint);
    }

    private void drawBeams(Canvas canvas) {
        for (Beam beam : beams) {
            fillPaint.setColor(colorPrimary);
            tempRect.set(beam.x - dp(4f), beam.y, beam.x + dp(4f), beam.y + dp(20f));
            canvas.drawRoundRect(tempRect, dp(4f), dp(4f), fillPaint);

            fillPaint.setColor(colorPrimaryDark);
            tempRect.set(beam.x - dp(2f), beam.y + dp(2f), beam.x + dp(2f), beam.y + dp(18f));
            canvas.drawRoundRect(tempRect, dp(2f), dp(2f), fillPaint);
        }
    }

    private void drawTrackAndCharacter(Canvas canvas) {
        float trackY = getTrackCenterY();
        float margin = dp(20f);

        // Thanh trượt ngang ở phía dưới màn hình.
        tempRect.set(margin, trackY - dp(5f), getWidth() - margin, trackY + dp(5f));
        fillPaint.setColor(colorSelected);
        canvas.drawRoundRect(tempRect, dp(5f), dp(5f), fillPaint);
        strokePaint.setColor(colorBorder);
        strokePaint.setStrokeWidth(dp(1.2f));
        canvas.drawRoundRect(tempRect, dp(5f), dp(5f), strokePaint);

        // Nhân vật trên thanh trượt và nòng bắn hướng lên trên.
        float cx = characterX;
        float cy = trackY - dp(18f);

        fillPaint.setColor(colorPrimaryDark);
        tempRect.set(cx - dp(4.5f), cy - dp(22f), cx + dp(4.5f), cy - dp(8f));
        canvas.drawRoundRect(tempRect, dp(3f), dp(3f), fillPaint);

        fillPaint.setColor(colorSurface);
        canvas.drawCircle(cx, cy, dp(15f), fillPaint);
        strokePaint.setColor(colorPrimaryDark);
        strokePaint.setStrokeWidth(dp(2f));
        canvas.drawCircle(cx, cy, dp(15f), strokePaint);

        fillPaint.setColor(colorText);
        canvas.drawCircle(cx - dp(5f), cy - dp(2f), dp(2f), fillPaint);
        canvas.drawCircle(cx + dp(5f), cy - dp(2f), dp(2f), fillPaint);

        fillPaint.setColor(colorPrimaryDark);
        tempRect.set(cx - dp(18f), trackY - dp(6f), cx + dp(18f), trackY + dp(6f));
        canvas.drawRoundRect(tempRect, dp(6f), dp(6f), fillPaint);
    }

    private int findBoxAt(float x, float y) {
        for (int i = 0; i < OPTION_COUNT; i++) {
            if (targetRects[i].contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    private int findAimedBox() {
        for (int i = 0; i < OPTION_COUNT; i++) {
            if (characterX >= targetRects[i].left && characterX <= targetRects[i].right) {
                return i;
            }
        }
        return -1;
    }

    private float getTrackCenterY() {
        return getHeight() - dp(22f);
    }

    private float getCannonTipY() {
        return getTrackCenterY() - dp(38f);
    }

    private float clampX(float x) {
        float minX = dp(28f);
        float maxX = Math.max(minX, getWidth() - dp(28f));
        return Math.max(minX, Math.min(maxX, x));
    }

    private float dp(float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics());
    }

    private float sp(float value) {
        return TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, value, getResources().getDisplayMetrics());
    }
}
