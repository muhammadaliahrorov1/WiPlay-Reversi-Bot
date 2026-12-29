package com.alinbu.wiplaybot;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.MotionEvent;
import android.view.View;

public class ReversiBoardView extends View {

    public interface OnCellClickListener {
        void onCellClick(int row, int col);
    }

    private int[][] board = ReversiEngine.createInitialBoard();
    private boolean[][] validMoves = new boolean[ReversiEngine.SIZE][ReversiEngine.SIZE];
    private int lastRow = -1;
    private int lastCol = -1;
    private int hintRow = -1;
    private int hintCol = -1;
    private boolean showValidMoves = true;
    private boolean interactionEnabled = true;

    private OnCellClickListener clickListener;

    private final Paint boardFramePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lightTilePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint darkTilePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint discPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint discRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint validDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint validRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lastMovePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint hintRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF frameRect = new RectF();
    private final RectF cellRect = new RectF();

    private float boardLeft;
    private float boardTop;
    private float cellSize;
    private float labelPadding;

    public ReversiBoardView(Context context) {
        super(context);
        initPaints();
    }

    private void initPaints() {
        boardFramePaint.setColor(Color.rgb(30, 41, 59));
        lightTilePaint.setColor(Color.rgb(16, 118, 86));
        darkTilePaint.setColor(Color.rgb(11, 96, 70));

        gridPaint.setColor(Color.argb(120, 4, 47, 36));
        gridPaint.setStyle(Paint.Style.STROKE);

        dotPaint.setColor(Color.argb(160, 4, 47, 36));

        labelPaint.setColor(Color.rgb(148, 163, 184));
        labelPaint.setTextAlign(Paint.Align.CENTER);

        shadowPaint.setColor(Color.argb(100, 0, 0, 0));

        discRimPaint.setStyle(Paint.Style.STROKE);

        validDotPaint.setColor(Color.argb(140, 226, 232, 240));
        validRingPaint.setColor(Color.argb(90, 255, 255, 255));
        validRingPaint.setStyle(Paint.Style.STROKE);

        lastMovePaint.setColor(Color.rgb(250, 204, 21));

        hintFillPaint.setColor(Color.argb(65, 251, 191, 36));
        hintRingPaint.setColor(Color.rgb(251, 191, 36));
        hintRingPaint.setStyle(Paint.Style.STROKE);
    }

    public void setOnCellClickListener(OnCellClickListener listener) {
        this.clickListener = listener;
    }

    public void setBoard(int[][] newBoard) {
        this.board = ReversiEngine.copyBoard(newBoard);
        invalidate();
    }

    public void setValidMoves(boolean[][] moves) {
        this.validMoves = new boolean[ReversiEngine.SIZE][ReversiEngine.SIZE];
        if (moves != null) {
            for (int r = 0; r < ReversiEngine.SIZE; r++) {
                System.arraycopy(moves[r], 0, this.validMoves[r], 0, ReversiEngine.SIZE);
            }
        }
        invalidate();
    }

    public void setLastMove(int row, int col) {
        this.lastRow = row;
        this.lastCol = col;
        invalidate();
    }

    public void setHintMove(int row, int col) {
        this.hintRow = row;
        this.hintCol = col;
        invalidate();
    }

    public void setShowValidMoves(boolean show) {
        this.showValidMoves = show;
        invalidate();
    }

    public void setInteractionEnabled(boolean enabled) {
        this.interactionEnabled = enabled;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        int size;
        if (height > 0 && MeasureSpec.getMode(heightMeasureSpec) != MeasureSpec.UNSPECIFIED) {
            size = Math.min(width, height);
        } else {
            size = width;
        }
        setMeasuredDimension(size, size);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        int w = getWidth();
        int h = getHeight();
        float totalSize = Math.min(w, h);
        if (totalSize <= 0f) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;

        labelPadding = Math.max(18f * density, totalSize * 0.065f);
        float boardSize = totalSize - labelPadding * 2f;
        if (boardSize <= 0f) {
            return;
        }
        cellSize = boardSize / ReversiEngine.SIZE;
        boardLeft = (w - boardSize) / 2f;
        boardTop = (h - boardSize) / 2f;

        float framePad = Math.max(5f * density, cellSize * 0.14f);
        frameRect.set(
            boardLeft - framePad,
            boardTop - framePad,
            boardLeft + boardSize + framePad,
            boardTop + boardSize + framePad
        );
        float cornerRadius = 12f * density;
        canvas.drawRoundRect(frameRect, cornerRadius, cornerRadius, boardFramePaint);

        // Tiles and grid
        gridPaint.setStrokeWidth(Math.max(1f, density));
        for (int r = 0; r < ReversiEngine.SIZE; r++) {
            for (int c = 0; c < ReversiEngine.SIZE; c++) {
                float left = boardLeft + c * cellSize;
                float top = boardTop + r * cellSize;
                cellRect.set(left, top, left + cellSize, top + cellSize);

                Paint tilePaint = ((r + c) % 2 == 0) ? lightTilePaint : darkTilePaint;
                canvas.drawRect(cellRect, tilePaint);

                if (r == hintRow && c == hintCol) {
                    canvas.drawRect(cellRect, hintFillPaint);
                }
                canvas.drawRect(cellRect, gridPaint);
            }
        }

        // Classic board guide dots (2,2), (2,6), (6,2), (6,6)
        float guideRadius = Math.max(2.5f * density, cellSize * 0.075f);
        int[] guideCoords = {2, 6};
        for (int r : guideCoords) {
            for (int c : guideCoords) {
                canvas.drawCircle(
                    boardLeft + c * cellSize,
                    boardTop + r * cellSize,
                    guideRadius,
                    dotPaint
                );
            }
        }

        // Coordinate labels A-H, 1-8
        labelPaint.setTextSize(Math.max(10f * density, cellSize * 0.28f));
        Paint.FontMetrics fm = labelPaint.getFontMetrics();
        float textVerticalOffset = -(fm.ascent + fm.descent) / 2f;
        for (int i = 0; i < ReversiEngine.SIZE; i++) {
            String colLabel = String.valueOf((char) ('A' + i));
            float cx = boardLeft + (i + 0.5f) * cellSize;
            canvas.drawText(colLabel, cx, boardTop - labelPadding * 0.45f + textVerticalOffset, labelPaint);
            canvas.drawText(colLabel, cx, boardTop + boardSize + labelPadding * 0.52f + textVerticalOffset, labelPaint);

            String rowLabel = String.valueOf(i + 1);
            float cy = boardTop + (i + 0.5f) * cellSize + textVerticalOffset;
            canvas.drawText(rowLabel, boardLeft - labelPadding * 0.5f, cy, labelPaint);
            canvas.drawText(rowLabel, boardLeft + boardSize + labelPadding * 0.5f, cy, labelPaint);
        }

        // Discs, legal move hints, and best-move ring
        float discRadius = cellSize * 0.40f;
        discRimPaint.setStrokeWidth(Math.max(1f, density * 1.1f));
        validRingPaint.setStrokeWidth(Math.max(1.2f, density * 1.4f));
        hintRingPaint.setStrokeWidth(Math.max(2.2f * density, cellSize * 0.07f));

        for (int r = 0; r < ReversiEngine.SIZE; r++) {
            for (int c = 0; c < ReversiEngine.SIZE; c++) {
                float cx = boardLeft + (c + 0.5f) * cellSize;
                float cy = boardTop + (r + 0.5f) * cellSize;
                int cell = board[r][c];

                if (cell == ReversiEngine.BLACK || cell == ReversiEngine.WHITE) {
                    canvas.drawCircle(cx, cy + density * 1.8f, discRadius, shadowPaint);

                    if (cell == ReversiEngine.BLACK) {
                        RadialGradient grad = new RadialGradient(
                            cx - discRadius * 0.3f,
                            cy - discRadius * 0.3f,
                            discRadius * 1.35f,
                            Color.rgb(71, 85, 105),
                            Color.rgb(15, 23, 42),
                            Shader.TileMode.CLAMP
                        );
                        discPaint.setShader(grad);
                        canvas.drawCircle(cx, cy, discRadius, discPaint);
                        discPaint.setShader(null);

                        discRimPaint.setColor(Color.rgb(100, 116, 139));
                        canvas.drawCircle(cx, cy, discRadius, discRimPaint);
                    } else {
                        RadialGradient grad = new RadialGradient(
                            cx - discRadius * 0.3f,
                            cy - discRadius * 0.3f,
                            discRadius * 1.35f,
                            Color.rgb(255, 255, 255),
                            Color.rgb(203, 213, 225),
                            Shader.TileMode.CLAMP
                        );
                        discPaint.setShader(grad);
                        canvas.drawCircle(cx, cy, discRadius, discPaint);
                        discPaint.setShader(null);

                        discRimPaint.setColor(Color.rgb(148, 163, 184));
                        canvas.drawCircle(cx, cy, discRadius, discRimPaint);
                    }

                    if (r == lastRow && c == lastCol) {
                        canvas.drawCircle(cx, cy, discRadius * 0.22f, lastMovePaint);
                    }
                } else {
                    if (showValidMoves && validMoves[r][c]) {
                        canvas.drawCircle(cx, cy, cellSize * 0.13f, validDotPaint);
                        canvas.drawCircle(cx, cy, cellSize * 0.24f, validRingPaint);
                    }
                    if (r == hintRow && c == hintCol) {
                        canvas.drawCircle(cx, cy, cellSize * 0.34f, hintRingPaint);
                    }
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!interactionEnabled || clickListener == null) {
            return false;
        }
        if (event.getAction() == MotionEvent.ACTION_UP) {
            float x = event.getX();
            float y = event.getY();
            if (x >= boardLeft && x < boardLeft + cellSize * ReversiEngine.SIZE
                && y >= boardTop && y < boardTop + cellSize * ReversiEngine.SIZE) {
                int col = (int) ((x - boardLeft) / cellSize);
                int row = (int) ((y - boardTop) / cellSize);
                if (ReversiEngine.isInBounds(row, col)) {
                    clickListener.onCellClick(row, col);
                    performClick();
                    return true;
                }
            }
        }
        return event.getAction() == MotionEvent.ACTION_DOWN;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
