package com.alinbu.wiplaybot;

public class ReversiEngine {

    private static final int SIZE = 8;

    public static boolean isValid(int[][] board, int row, int col, int player) {
        if (row < 0 || row >= SIZE || col < 0 || col >= SIZE)
            return false;

        if (board[row][col] != 0) return false;

        int opponent = -player;

        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;

                int r = row + dr;
                int c = col + dc;
                boolean foundOpponent = false;

                while (r >= 0 && r < SIZE && c >= 0 && c < SIZE) {
                    if (board[r][c] == opponent) {
                        foundOpponent = true;
                    } else if (board[r][c] == player) {
                        if (foundOpponent) return true;
                        break;
                    } else {
                        break;
                    }

                    r += dr;
                    c += dc;
                }
            }
        }
        return false;
    }

    public static int bestMove(int[][] board, int player) {
        int bestScore = Integer.MIN_VALUE;
        int bestMove = -1;

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (isValid(board, r, c, player)) {
                    int score = 0;

                    if ((r == 0 || r == 7) &&
                        (c == 0 || c == 7)) score += 100;

                    if (r == 0 || r == 7 ||
                        c == 0 || c == 7) score += 10;

                    if (score > bestScore) {
                        bestScore = score;
                        bestMove = r * SIZE + c;
                    }
                }
            }
        }
        return bestMove;
    }
}
