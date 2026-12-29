package com.alinbu.wiplaybot;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int COLOR_BG = Color.rgb(15, 23, 42);
    private static final int COLOR_CARD = Color.rgb(30, 41, 59);
    private static final int COLOR_CARD_LIGHT = Color.rgb(51, 65, 85);
    private static final int COLOR_TEXT = Color.rgb(248, 250, 252);
    private static final int COLOR_MUTED = Color.rgb(148, 163, 184);
    private static final int COLOR_EMERALD = Color.rgb(16, 185, 129);
    private static final int COLOR_EMERALD_DARK = Color.rgb(5, 150, 105);
    private static final int COLOR_AMBER = Color.rgb(245, 158, 11);
    private static final int COLOR_RED = Color.rgb(239, 68, 68);
    private static final int COLOR_BLUE = Color.rgb(59, 130, 246);

    private static final int[] DIFFICULTY_DEPTHS = {1, 3, 4, 5};
    private static final String[] DIFFICULTY_LABELS = {"Oson", "O‘rta", "Qiyin", "Ekspert"};

    private static class GameSnapshot {
        final int[][] board;
        final int currentPlayer;
        final int lastRow;
        final int lastCol;

        GameSnapshot(int[][] board, int currentPlayer, int lastRow, int lastCol) {
            this.board = ReversiEngine.copyBoard(board);
            this.currentPlayer = currentPlayer;
            this.lastRow = lastRow;
            this.lastCol = lastCol;
        }
    }

    private int[][] board = ReversiEngine.createInitialBoard();
    private int currentPlayer = ReversiEngine.BLACK;
    private int humanPlayer = ReversiEngine.BLACK;
    private int lastRow = -1;
    private int lastCol = -1;
    private int difficultyIndex = 2; // Qiyin (depth 4)
    private boolean analyzerMode = false;
    private int brushValue = ReversiEngine.BLACK;
    private boolean isAiThinking = false;
    private boolean gameOverShown = false;
    private int searchGeneration = 0;

    private final Deque<GameSnapshot> history = new ArrayDeque<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ReversiBoardView boardView;
    private TextView serviceStatusText;
    private TextView blackScoreText;
    private TextView whiteScoreText;
    private TextView statusText;
    private TextView hintBannerText;

    private Button playModeBtn;
    private Button analyzeModeBtn;
    private LinearLayout playOptionsRow;
    private LinearLayout analyzeOptionsRow;
    private Button difficultyBtn;
    private Button sideBtn;
    private Button brushBlackBtn;
    private Button brushWhiteBtn;
    private Button brushEmptyBtn;
    private Button turnToggleBtn;
    private Button hintBtn;
    private Button undoBtn;
    private Button resetBtn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(COLOR_BG);
        scrollView.setFillViewport(true);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(18), dp(16), dp(20));
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        scrollView.addView(root, new ScrollView.LayoutParams(
            ScrollView.LayoutParams.MATCH_PARENT,
            ScrollView.LayoutParams.WRAP_CONTENT
        ));

        buildHeader(root);
        buildModeSwitch(root);
        buildScoreBar(root);
        buildBoard(root);
        buildHintBanner(root);
        buildOptionsRows(root);
        buildActionButtons(root);

        setContentView(scrollView);
        refreshUI();
        scheduleAiTurnIfNeeded();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateServiceBadge();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        searchGeneration++;
        mainHandler.removeCallbacksAndMessages(null);
        executor.shutdownNow();
    }

    private void buildHeader(LinearLayout parent) {
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams headerParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        headerParams.bottomMargin = dp(12);
        header.setLayoutParams(headerParams);

        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(LinearLayout.VERTICAL);
        titleWrap.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView title = new TextView(this);
        title.setText(getString(R.string.app_name));
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView subtitle = new TextView(this);
        subtitle.setText(getString(R.string.app_subtitle));
        subtitle.setTextColor(COLOR_MUTED);
        subtitle.setTextSize(12);

        titleWrap.addView(title);
        titleWrap.addView(subtitle);

        serviceStatusText = new TextView(this);
        serviceStatusText.setTextSize(11);
        serviceStatusText.setTypeface(Typeface.DEFAULT_BOLD);
        serviceStatusText.setPadding(dp(10), dp(6), dp(10), dp(6));
        serviceStatusText.setOnClickListener(v -> openAccessibilitySettings());

        header.addView(titleWrap);
        header.addView(serviceStatusText);
        parent.addView(header);
        updateServiceBadge();
    }

    private void buildModeSwitch(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackground(roundRect(COLOR_CARD, dp(12)));
        row.setPadding(dp(4), dp(4), dp(4), dp(4));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(10);
        row.setLayoutParams(params);

        playModeBtn = makeCompactButton("AI bilan o‘ynash", COLOR_EMERALD_DARK, COLOR_TEXT);
        analyzeModeBtn = makeCompactButton("Tahlil rejimi", Color.TRANSPARENT, COLOR_MUTED);

        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(0, dp(38), 1f);
        playModeBtn.setLayoutParams(btnParams);
        analyzeModeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1f));

        playModeBtn.setOnClickListener(v -> switchMode(false));
        analyzeModeBtn.setOnClickListener(v -> switchMode(true));

        row.addView(playModeBtn);
        row.addView(analyzeModeBtn);
        parent.addView(row);
    }

    private void buildScoreBar(LinearLayout parent) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(roundRect(COLOR_CARD, dp(14)));
        card.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(10);
        card.setLayoutParams(params);

        blackScoreText = new TextView(this);
        blackScoreText.setTextColor(COLOR_TEXT);
        blackScoreText.setTextSize(15);
        blackScoreText.setTypeface(Typeface.DEFAULT_BOLD);
        blackScoreText.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        blackScoreText.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        statusText = new TextView(this);
        statusText.setTextColor(COLOR_AMBER);
        statusText.setTextSize(13);
        statusText.setTypeface(Typeface.DEFAULT_BOLD);
        statusText.setGravity(Gravity.CENTER);
        statusText.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f));

        whiteScoreText = new TextView(this);
        whiteScoreText.setTextColor(COLOR_TEXT);
        whiteScoreText.setTextSize(15);
        whiteScoreText.setTypeface(Typeface.DEFAULT_BOLD);
        whiteScoreText.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        whiteScoreText.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        card.addView(blackScoreText);
        card.addView(statusText);
        card.addView(whiteScoreText);
        parent.addView(card);
    }

    private void buildBoard(LinearLayout parent) {
        boardView = new ReversiBoardView(this);
        LinearLayout.LayoutParams boardParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        boardParams.bottomMargin = dp(8);
        boardView.setLayoutParams(boardParams);
        boardView.setOnCellClickListener(this::handleCellClick);
        parent.addView(boardView);
    }

    private void buildHintBanner(LinearLayout parent) {
        hintBannerText = new TextView(this);
        hintBannerText.setTextColor(COLOR_MUTED);
        hintBannerText.setTextSize(13);
        hintBannerText.setGravity(Gravity.CENTER);
        hintBannerText.setBackground(roundRect(COLOR_CARD, dp(10)));
        hintBannerText.setPadding(dp(12), dp(8), dp(12), dp(8));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.bottomMargin = dp(10);
        hintBannerText.setLayoutParams(params);
        parent.addView(hintBannerText);
    }

    private void buildOptionsRows(LinearLayout parent) {
        // Play mode options
        playOptionsRow = new LinearLayout(this);
        playOptionsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.bottomMargin = dp(10);
        playOptionsRow.setLayoutParams(rowParams);

        difficultyBtn = makeCompactButton("", COLOR_CARD_LIGHT, COLOR_TEXT);
        sideBtn = makeCompactButton("", COLOR_CARD_LIGHT, COLOR_TEXT);

        LinearLayout.LayoutParams leftP = new LinearLayout.LayoutParams(0, dp(40), 1f);
        leftP.rightMargin = dp(6);
        difficultyBtn.setLayoutParams(leftP);

        LinearLayout.LayoutParams rightP = new LinearLayout.LayoutParams(0, dp(40), 1f);
        rightP.leftMargin = dp(6);
        sideBtn.setLayoutParams(rightP);

        difficultyBtn.setOnClickListener(v -> {
            difficultyIndex = (difficultyIndex + 1) % DIFFICULTY_DEPTHS.length;
            refreshUI();
        });

        sideBtn.setOnClickListener(v -> {
            humanPlayer = -humanPlayer;
            resetGame();
        });

        playOptionsRow.addView(difficultyBtn);
        playOptionsRow.addView(sideBtn);
        parent.addView(playOptionsRow);

        // Analyzer mode options
        analyzeOptionsRow = new LinearLayout(this);
        analyzeOptionsRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams aParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        aParams.bottomMargin = dp(10);
        analyzeOptionsRow.setLayoutParams(aParams);

        brushBlackBtn = makeCompactButton("● Qora", COLOR_EMERALD_DARK, COLOR_TEXT);
        brushWhiteBtn = makeCompactButton("○ Oq", COLOR_CARD_LIGHT, COLOR_TEXT);
        brushEmptyBtn = makeCompactButton("× Bo‘sh", COLOR_CARD_LIGHT, COLOR_TEXT);
        turnToggleBtn = makeCompactButton("Navbat: ●", COLOR_BLUE, COLOR_TEXT);

        for (int i = 0; i < 4; i++) {
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(40), 1f);
            if (i < 3) p.rightMargin = dp(4);
            View b = i == 0 ? brushBlackBtn : i == 1 ? brushWhiteBtn : i == 2 ? brushEmptyBtn : turnToggleBtn;
            b.setLayoutParams(p);
        }

        brushBlackBtn.setOnClickListener(v -> {
            brushValue = ReversiEngine.BLACK;
            refreshUI();
        });
        brushWhiteBtn.setOnClickListener(v -> {
            brushValue = ReversiEngine.WHITE;
            refreshUI();
        });
        brushEmptyBtn.setOnClickListener(v -> {
            brushValue = ReversiEngine.EMPTY;
            refreshUI();
        });
        turnToggleBtn.setOnClickListener(v -> {
            currentPlayer = -currentPlayer;
            boardView.setHintMove(-1, -1);
            refreshUI();
        });

        analyzeOptionsRow.addView(brushBlackBtn);
        analyzeOptionsRow.addView(brushWhiteBtn);
        analyzeOptionsRow.addView(brushEmptyBtn);
        analyzeOptionsRow.addView(turnToggleBtn);
        parent.addView(analyzeOptionsRow);
    }

    private void buildActionButtons(LinearLayout parent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowParams.bottomMargin = dp(10);
        row.setLayoutParams(rowParams);

        hintBtn = makeCompactButton("Tavsiya", COLOR_AMBER, COLOR_BG);
        undoBtn = makeCompactButton("Ortga", COLOR_CARD_LIGHT, COLOR_TEXT);
        resetBtn = makeCompactButton("Yangi o‘yin", COLOR_EMERALD, COLOR_BG);

        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, dp(46), 1.1f);
        p1.rightMargin = dp(6);
        hintBtn.setLayoutParams(p1);

        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, dp(46), 0.9f);
        p2.leftMargin = dp(3);
        p2.rightMargin = dp(3);
        undoBtn.setLayoutParams(p2);

        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(0, dp(46), 1.1f);
        p3.leftMargin = dp(6);
        resetBtn.setLayoutParams(p3);

        hintBtn.setOnClickListener(v -> requestHintMove());
        undoBtn.setOnClickListener(v -> undoMove());
        resetBtn.setOnClickListener(v -> resetGame());

        row.addView(hintBtn);
        row.addView(undoBtn);
        row.addView(resetBtn);
        parent.addView(row);

        Button settingsBtn = makeCompactButton("Accessibility ruxsatini ochish", COLOR_CARD, COLOR_MUTED);
        LinearLayout.LayoutParams settingsParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(42)
        );
        settingsBtn.setLayoutParams(settingsParams);
        settingsBtn.setOnClickListener(v -> openAccessibilitySettings());
        parent.addView(settingsBtn);
    }

    private void switchMode(boolean analyze) {
        if (this.analyzerMode == analyze) return;
        searchGeneration++;
        isAiThinking = false;
        mainHandler.removeCallbacksAndMessages(null);
        this.analyzerMode = analyze;
        boardView.setHintMove(-1, -1);
        refreshUI();
        if (!analyzerMode) {
            scheduleAiTurnIfNeeded();
        }
    }

    private void handleCellClick(int row, int col) {
        if (analyzerMode) {
            board[row][col] = brushValue;
            boardView.setHintMove(-1, -1);
            lastRow = -1;
            lastCol = -1;
            hintBannerText.setText("Taxta yangilandi. Eng yaxshi yurish uchun «Tavsiya» bosing.");
            refreshUI();
            return;
        }

        if (isAiThinking || currentPlayer != humanPlayer) {
            return;
        }

        if (!ReversiEngine.isValid(board, row, col, currentPlayer)) {
            return;
        }

        pushSnapshot();
        ReversiEngine.applyMoveInPlace(board, row, col, currentPlayer);
        lastRow = row;
        lastCol = col;
        boardView.setHintMove(-1, -1);
        hintBannerText.setText("Sizning yurishingiz: " + formatCell(row, col));
        advanceTurn();
    }

    private void advanceTurn() {
        int nextPlayer = -currentPlayer;
        if (ReversiEngine.hasAnyMove(board, nextPlayer)) {
            currentPlayer = nextPlayer;
        } else if (ReversiEngine.hasAnyMove(board, currentPlayer)) {
            String skipped = (nextPlayer == ReversiEngine.BLACK) ? "Qora" : "Oq";
            Toast.makeText(this, skipped + "da yurish yo‘q — o‘tkazib yuborildi", Toast.LENGTH_SHORT).show();
        } else {
            currentPlayer = nextPlayer;
            refreshUI();
            showGameOverDialog();
            return;
        }
        refreshUI();
        scheduleAiTurnIfNeeded();
    }

    private void scheduleAiTurnIfNeeded() {
        if (analyzerMode || ReversiEngine.isGameOver(board) || currentPlayer == humanPlayer) {
            return;
        }

        isAiThinking = true;
        final int gen = ++searchGeneration;
        final int[][] boardCopy = ReversiEngine.copyBoard(board);
        final int aiColor = currentPlayer;
        final int depth = DIFFICULTY_DEPTHS[difficultyIndex];
        refreshUI();

        mainHandler.postDelayed(() -> {
            if (gen != searchGeneration || isFinishing()) return;
            executor.execute(() -> {
                final ReversiEngine.Move move = ReversiEngine.findBestMove(boardCopy, aiColor, depth);
                mainHandler.post(() -> {
                    if (gen != searchGeneration || isFinishing()) return;
                    isAiThinking = false;
                    if (move != null) {
                        ReversiEngine.applyMoveInPlace(board, move.row, move.col, aiColor);
                        lastRow = move.row;
                        lastCol = move.col;
                        boardView.setHintMove(-1, -1);
                        hintBannerText.setText("Bot yurdi: " + move.toNotation() + " (" + move.flips + " dona ag‘darildi)");
                    }
                    advanceTurn();
                });
            });
        }, 320);
    }

    private void requestHintMove() {
        if (isAiThinking) return;
        if (!ReversiEngine.hasAnyMove(board, currentPlayer)) {
            hintBannerText.setText("Bu o‘yinchi uchun yurish mavjud emas.");
            boardView.setHintMove(-1, -1);
            return;
        }

        final int gen = ++searchGeneration;
        final int[][] boardCopy = ReversiEngine.copyBoard(board);
        final int playerToAnalyze = currentPlayer;
        final int depth = Math.max(4, DIFFICULTY_DEPTHS[difficultyIndex]);
        hintBannerText.setText("Eng yaxshi yurish hisoblanmoqda...");

        executor.execute(() -> {
            final ReversiEngine.Move best = ReversiEngine.findBestMove(boardCopy, playerToAnalyze, depth);
            mainHandler.post(() -> {
                if (gen != searchGeneration || isFinishing()) return;
                if (best != null) {
                    boardView.setHintMove(best.row, best.col);
                    String colorName = (playerToAnalyze == ReversiEngine.BLACK) ? "Qora" : "Oq";
                    hintBannerText.setText(
                        "Tavsiya (" + colorName + "): " + best.toNotation()
                            + " • " + best.flips + " ta tosh • baho: " + best.score
                    );
                } else {
                    hintBannerText.setText("Yurish topilmadi.");
                }
            });
        });
    }

    private void pushSnapshot() {
        history.push(new GameSnapshot(board, currentPlayer, lastRow, lastCol));
    }

    private void undoMove() {
        if (analyzerMode) {
            Toast.makeText(this, "Tahlil rejimida toshni to‘g‘ridan-to‘g‘ri o‘zgartiring", Toast.LENGTH_SHORT).show();
            return;
        }
        if (history.isEmpty()) {
            return;
        }
        searchGeneration++;
        isAiThinking = false;
        mainHandler.removeCallbacksAndMessages(null);
        GameSnapshot prev = history.pop();
        board = prev.board;
        currentPlayer = prev.currentPlayer;
        lastRow = prev.lastRow;
        lastCol = prev.lastCol;
        gameOverShown = false;
        boardView.setHintMove(-1, -1);
        hintBannerText.setText("Oxirgi yurish bekor qilindi.");
        refreshUI();
    }

    private void resetGame() {
        searchGeneration++;
        isAiThinking = false;
        gameOverShown = false;
        mainHandler.removeCallbacksAndMessages(null);
        history.clear();
        board = ReversiEngine.createInitialBoard();
        currentPlayer = ReversiEngine.BLACK;
        lastRow = -1;
        lastCol = -1;
        boardView.setHintMove(-1, -1);
        hintBannerText.setText("O‘yin boshlandi! Katakni bosib yuring yoki «Tavsiya» oling.");
        refreshUI();
        scheduleAiTurnIfNeeded();
    }

    private void showGameOverDialog() {
        if (gameOverShown || isFinishing()) return;
        gameOverShown = true;

        int black = ReversiEngine.countDiscs(board, ReversiEngine.BLACK);
        int white = ReversiEngine.countDiscs(board, ReversiEngine.WHITE);

        String title;
        if (black == white) {
            title = "Durrang!";
        } else {
            boolean blackWon = black > white;
            boolean humanWon = (humanPlayer == ReversiEngine.BLACK) == blackWon;
            title = humanWon ? "Tabriklaymiz, yutdingiz!" : "Bot g‘alaba qozondi";
        }

        new AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage("Yakuniy natija:\n● Qora: " + black + "\n○ Oq: " + white)
            .setPositiveButton("Qayta o‘ynash", (d, w) -> resetGame())
            .setNegativeButton("Yopish", null)
            .show();
    }

    private void refreshUI() {
        int black = ReversiEngine.countDiscs(board, ReversiEngine.BLACK);
        int white = ReversiEngine.countDiscs(board, ReversiEngine.WHITE);
        blackScoreText.setText("● Qora: " + black);
        whiteScoreText.setText("○ Oq: " + white);

        if (analyzerMode) {
            statusText.setText("Tahlil rejimi");
        } else if (ReversiEngine.isGameOver(board)) {
            statusText.setText("O‘yin tugadi");
        } else if (isAiThinking) {
            statusText.setText("Bot o‘ylamoqda...");
        } else if (currentPlayer == humanPlayer) {
            statusText.setText("Sizning navbatingiz");
        } else {
            statusText.setText("Bot navbati");
        }

        playModeBtn.setBackground(roundRect(analyzerMode ? Color.TRANSPARENT : COLOR_EMERALD_DARK, dp(9)));
        playModeBtn.setTextColor(analyzerMode ? COLOR_MUTED : COLOR_TEXT);
        analyzeModeBtn.setBackground(roundRect(analyzerMode ? COLOR_EMERALD_DARK : Color.TRANSPARENT, dp(9)));
        analyzeModeBtn.setTextColor(analyzerMode ? COLOR_TEXT : COLOR_MUTED);

        playOptionsRow.setVisibility(analyzerMode ? View.GONE : View.VISIBLE);
        analyzeOptionsRow.setVisibility(analyzerMode ? View.VISIBLE : View.GONE);

        difficultyBtn.setText("Daraja: " + DIFFICULTY_LABELS[difficultyIndex]);
        sideBtn.setText("Siz: " + (humanPlayer == ReversiEngine.BLACK ? "● Qora" : "○ Oq"));

        brushBlackBtn.setBackground(roundRect(brushValue == ReversiEngine.BLACK ? COLOR_EMERALD_DARK : COLOR_CARD_LIGHT, dp(9)));
        brushWhiteBtn.setBackground(roundRect(brushValue == ReversiEngine.WHITE ? COLOR_EMERALD_DARK : COLOR_CARD_LIGHT, dp(9)));
        brushEmptyBtn.setBackground(roundRect(brushValue == ReversiEngine.EMPTY ? COLOR_EMERALD_DARK : COLOR_CARD_LIGHT, dp(9)));
        turnToggleBtn.setText("Navbat: " + (currentPlayer == ReversiEngine.BLACK ? "●" : "○"));

        undoBtn.setEnabled(!analyzerMode && !history.isEmpty());
        undoBtn.setAlpha(undoBtn.isEnabled() ? 1f : 0.45f);

        boardView.setBoard(board);
        boardView.setLastMove(lastRow, lastCol);
        boardView.setShowValidMoves(!analyzerMode && !isAiThinking && currentPlayer == humanPlayer);
        boardView.setValidMoves(buildValidMask(board, currentPlayer));
        boardView.setInteractionEnabled(analyzerMode || (!isAiThinking && currentPlayer == humanPlayer));

        if (hintBannerText.getText() == null || hintBannerText.getText().length() == 0) {
            hintBannerText.setText("Tayyor! Katakni bosing yoki «Tavsiya» tugmasidan foydalaning.");
        }
    }

    private boolean[][] buildValidMask(int[][] b, int player) {
        boolean[][] mask = new boolean[ReversiEngine.SIZE][ReversiEngine.SIZE];
        List<ReversiEngine.Move> moves = ReversiEngine.getValidMoves(b, player);
        for (ReversiEngine.Move m : moves) {
            mask[m.row][m.col] = true;
        }
        return mask;
    }

    private void updateServiceBadge() {
        boolean active = BotAccessibilityService.isConnected();
        if (active) {
            serviceStatusText.setText("● Xizmat faol");
            serviceStatusText.setTextColor(Color.rgb(167, 243, 208));
            serviceStatusText.setBackground(roundRect(COLOR_EMERALD_DARK, dp(99)));
        } else {
            serviceStatusText.setText("○ Xizmat o‘chiq");
            serviceStatusText.setTextColor(Color.rgb(254, 202, 202));
            serviceStatusText.setBackground(roundRect(Color.argb(120, 127, 29, 29), dp(99)));
        }
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            Toast.makeText(this, "Sozlamalarni ochib bo‘lmadi", Toast.LENGTH_SHORT).show();
        }
    }

    private Button makeCompactButton(String text, int bgColor, int textColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setAllCaps(false);
        btn.setTextColor(textColor);
        btn.setTextSize(13);
        btn.setTypeface(Typeface.DEFAULT_BOLD);
        btn.setBackground(roundRect(bgColor, dp(10)));
        btn.setPadding(dp(8), dp(4), dp(8), dp(4));
        btn.setStateListAnimator(null);
        return btn;
    }

    private GradientDrawable roundRect(int color, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radiusPx);
        return d;
    }

    private String formatCell(int row, int col) {
        return "" + ((char) ('A' + col)) + (row + 1);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
