package com.alinbu.wiplaybot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ReversiEngine {

    public static final int SIZE = 8;
    public static final int EMPTY = 0;
    public static final int BLACK = 1;
    public static final int WHITE = -1;

    private static final int INF = 1_000_000;
    private static final int[][] DIRECTIONS = {
        {-1, -1}, {-1, 0}, {-1, 1},
        {0, -1},           {0, 1},
        {1, -1},  {1, 0},  {1, 1}
    };

    private static final int[][] POSITION_WEIGHTS = {
        {120, -25,  20,   5,   5,  20, -25, 120},
        {-25, -45,  -5,  -5,  -5,  -5, -45, -25},
        { 20,  -5,  15,   3,   3,  15,  -5,  20},
        {  5,  -5,   3,   3,   3,   3,  -5,   5},
        {  5,  -5,   3,   3,   3,   3,  -5,   5},
        { 20,  -5,  15,   3,   3,  15,  -5,  20},
        {-25, -45,  -5,  -5,  -5,  -5, -45, -25},
        {120, -25,  20,   5,   5,  20, -25, 120}
    };

    private static final int[][] CORNERS = {
        {0, 0}, {0, 7}, {7, 0}, {7, 7}
    };

    public static class Move {
        public final int row;
        public final int col;
        public final int flips;
        public final int score;

        public Move(int row, int col, int flips, int score) {
            this.row = row;
            this.col = col;
            this.flips = flips;
            this.score = score;
        }

        public int toIndex() {
            return row * SIZE + col;
        }

        public String toNotation() {
            char file = (char) ('A' + col);
            return "" + file + (row + 1);
        }
    }

    public static int[][] createInitialBoard() {
        int[][] board = new int[SIZE][SIZE];
        board[3][3] = WHITE;
        board[3][4] = BLACK;
        board[4][3] = BLACK;
        board[4][4] = WHITE;
        return board;
    }

    public static int[][] copyBoard(int[][] board) {
        int[][] copy = new int[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) {
            System.arraycopy(board[r], 0, copy[r], 0, SIZE);
        }
        return copy;
    }

    public static boolean isInBounds(int row, int col) {
        return row >= 0 && row < SIZE && col >= 0 && col < SIZE;
    }

    public static int countFlips(int[][] board, int row, int col, int player) {
        if (!isInBounds(row, col) || board[row][col] != EMPTY) {
            return 0;
        }
        int opponent = -player;
        int totalFlips = 0;

        for (int[] dir : DIRECTIONS) {
            int r = row + dir[0];
            int c = col + dir[1];
            int count = 0;

            while (isInBounds(r, c) && board[r][c] == opponent) {
                count++;
                r += dir[0];
                c += dir[1];
            }

            if (count > 0 && isInBounds(r, c) && board[r][c] == player) {
                totalFlips += count;
            }
        }
        return totalFlips;
    }

    public static boolean isValid(int[][] board, int row, int col, int player) {
        return countFlips(board, row, col, player) > 0;
    }

    public static List<Move> getValidMoves(int[][] board, int player) {
        List<Move> moves = new ArrayList<>();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                int flips = countFlips(board, r, c, player);
                if (flips > 0) {
                    moves.add(new Move(r, c, flips, POSITION_WEIGHTS[r][c]));
                }
            }
        }
        return moves;
    }

    public static boolean hasAnyMove(int[][] board, int player) {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (isValid(board, r, c, player)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static int[][] applyMove(int[][] board, int row, int col, int player) {
        int[][] next = copyBoard(board);
        applyMoveInPlace(next, row, col, player);
        return next;
    }

    public static int applyMoveInPlace(int[][] board, int row, int col, int player) {
        if (!isInBounds(row, col) || board[row][col] != EMPTY) {
            return 0;
        }
        int opponent = -player;
        int totalFlips = 0;

        for (int[] dir : DIRECTIONS) {
            int r = row + dir[0];
            int c = col + dir[1];
            int count = 0;

            while (isInBounds(r, c) && board[r][c] == opponent) {
                count++;
                r += dir[0];
                c += dir[1];
            }

            if (count > 0 && isInBounds(r, c) && board[r][c] == player) {
                int fr = row + dir[0];
                int fc = col + dir[1];
                for (int i = 0; i < count; i++) {
                    board[fr][fc] = player;
                    fr += dir[0];
                    fc += dir[1];
                }
                totalFlips += count;
            }
        }

        if (totalFlips > 0) {
            board[row][col] = player;
        }
        return totalFlips;
    }

    public static int countDiscs(int[][] board, int player) {
        int count = 0;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (board[r][c] == player) {
                    count++;
                }
            }
        }
        return count;
    }

    public static int countEmpty(int[][] board) {
        int count = 0;
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (board[r][c] == EMPTY) {
                    count++;
                }
            }
        }
        return count;
    }

    public static boolean isGameOver(int[][] board) {
        return !hasAnyMove(board, BLACK) && !hasAnyMove(board, WHITE);
    }

    /**
     * Backwards-compatible entry point returning row * 8 + col, or -1 if no valid move exists.
     */
    public static int bestMove(int[][] board, int player) {
        Move move = findBestMove(board, player, 4);
        return move != null ? move.toIndex() : -1;
    }

    public static int bestMove(int[][] board, int player, int depth) {
        Move move = findBestMove(board, player, depth);
        return move != null ? move.toIndex() : -1;
    }

    public static Move findBestMove(int[][] board, int player, int depth) {
        List<Move> moves = getValidMoves(board, player);
        if (moves.isEmpty()) {
            return null;
        }

        int emptyCount = countEmpty(board);
        int searchDepth = Math.max(1, depth);
        if (emptyCount <= searchDepth + 2 && emptyCount <= 10) {
            searchDepth = emptyCount;
        }

        orderMoves(board, moves, player);

        Move best = moves.get(0);
        int bestScore = -INF;
        int alpha = -INF;
        int beta = INF;

        for (Move move : moves) {
            int[][] next = applyMove(board, move.row, move.col, player);
            int score = -negamax(next, -player, searchDepth - 1, -beta, -alpha, false);
            if (score > bestScore) {
                bestScore = score;
                best = new Move(move.row, move.col, move.flips, score);
            }
            if (score > alpha) {
                alpha = score;
            }
        }

        return best;
    }

    private static int negamax(int[][] board, int player, int depth, int alpha, int beta, boolean prevPassed) {
        List<Move> moves = getValidMoves(board, player);

        if (moves.isEmpty()) {
            if (prevPassed) {
                return terminalScore(board, player);
            }
            return -negamax(board, -player, depth - 1, -beta, -alpha, true);
        }

        if (depth <= 0) {
            return evaluate(board, player);
        }

        orderMoves(board, moves, player);

        int bestScore = -INF;
        for (Move move : moves) {
            int[][] next = applyMove(board, move.row, move.col, player);
            int score = -negamax(next, -player, depth - 1, -beta, -alpha, false);
            if (score > bestScore) {
                bestScore = score;
            }
            if (score > alpha) {
                alpha = score;
            }
            if (alpha >= beta) {
                break;
            }
        }
        return bestScore;
    }

    private static void orderMoves(int[][] board, List<Move> moves, int player) {
        Collections.sort(moves, new Comparator<Move>() {
            @Override
            public int compare(Move a, Move b) {
                int wa = movePriority(board, a, player);
                int wb = movePriority(board, b, player);
                return Integer.compare(wb, wa);
            }
        });
    }

    private static int movePriority(int[][] board, Move move, int player) {
        int weight = dynamicSquareWeight(board, move.row, move.col, player);
        return weight * 10 + move.flips;
    }

    private static int dynamicSquareWeight(int[][] board, int r, int c, int player) {
        int w = POSITION_WEIGHTS[r][c];
        // Once a corner is occupied, adjacent C/X squares are much less risky.
        if ((r == 0 && c == 1) || (r == 1 && c == 0) || (r == 1 && c == 1)) {
            if (board[0][0] == player) return 25;
            if (board[0][0] == -player) return 5;
        }
        if ((r == 0 && c == 6) || (r == 1 && c == 7) || (r == 1 && c == 6)) {
            if (board[0][7] == player) return 25;
            if (board[0][7] == -player) return 5;
        }
        if ((r == 6 && c == 0) || (r == 7 && c == 1) || (r == 6 && c == 1)) {
            if (board[7][0] == player) return 25;
            if (board[7][0] == -player) return 5;
        }
        if ((r == 6 && c == 7) || (r == 7 && c == 6) || (r == 6 && c == 6)) {
            if (board[7][7] == player) return 25;
            if (board[7][7] == -player) return 5;
        }
        return w;
    }

    private static int terminalScore(int[][] board, int player) {
        int diff = countDiscs(board, player) - countDiscs(board, -player);
        if (diff > 0) return 50_000 + diff * 100;
        if (diff < 0) return -50_000 + diff * 100;
        return 0;
    }

    public static int evaluate(int[][] board, int player) {
        int opponent = -player;
        int myDiscs = 0;
        int oppDiscs = 0;
        int positional = 0;
        int myEdges = 0;
        int oppEdges = 0;

        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                int cell = board[r][c];
                if (cell == player) {
                    myDiscs++;
                    positional += dynamicSquareWeight(board, r, c, player);
                    if (r == 0 || r == SIZE - 1 || c == 0 || c == SIZE - 1) {
                        myEdges++;
                    }
                } else if (cell == opponent) {
                    oppDiscs++;
                    positional -= dynamicSquareWeight(board, r, c, opponent);
                    if (r == 0 || r == SIZE - 1 || c == 0 || c == SIZE - 1) {
                        oppEdges++;
                    }
                }
            }
        }

        int empty = SIZE * SIZE - (myDiscs + oppDiscs);
        if (empty == 0) {
            return terminalScore(board, player);
        }

        int myCorners = 0;
        int oppCorners = 0;
        for (int[] corner : CORNERS) {
            int cell = board[corner[0]][corner[1]];
            if (cell == player) myCorners++;
            else if (cell == opponent) oppCorners++;
        }

        int myMoves = getValidMoves(board, player).size();
        int oppMoves = getValidMoves(board, opponent).size();

        int mobilityScore = 0;
        if (myMoves + oppMoves > 0) {
            mobilityScore = (100 * (myMoves - oppMoves)) / (myMoves + oppMoves);
        }

        int discDiffScore = 0;
        if (myDiscs + oppDiscs > 0) {
            discDiffScore = (100 * (myDiscs - oppDiscs)) / (myDiscs + oppDiscs);
        }

        int cornerScore = 25 * (myCorners - oppCorners);
        int edgeScore = 4 * (myEdges - oppEdges);

        // Shift priority from mobility/position in opening to disc count in endgame.
        if (empty > 40) {
            return positional * 2 + mobilityScore * 5 + cornerScore * 12 + edgeScore;
        } else if (empty > 16) {
            return positional * 2 + mobilityScore * 4 + cornerScore * 14 + edgeScore * 2 + discDiffScore;
        } else {
            return positional + mobilityScore * 2 + cornerScore * 16 + edgeScore * 2 + discDiffScore * 8;
        }
    }
}
