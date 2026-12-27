package com.pookywu.tetris;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ElTetris {

    private static final double W_LANDING = -4.500158825082766;
    private static final double W_ROWS = 3.4181268101392694;
    private static final double W_ROW_TRANS = -3.2178882868487753;
    private static final double W_COL_TRANS = -9.348695305445199;
    private static final double W_HOLES = -7.899265427351652;
    private static final double W_WELLS = -3.3855972247263626;

    private static final int FULL = (1 << TetrisGame.COLS) - 1;
    private static final int ROW_TRANS_MASK = (1 << (TetrisGame.COLS + 1)) - 1;

    public static final class Ending {
        public final double score;
        public final int rot;
        public final int x;

        public Ending(double score, int rot, int x) {
            this.score = score;
            this.rot = rot;
            this.x = x;
        }
    }

    public static double evaluate(TetrisGame g, int targetRot, int targetX) {
        int[] rows = rowsToBits(g);
        int[] heights = heightsFromRows(rows);
        Sim sim = dropOn(rows, heights, g.kind, targetRot, targetX);
        return sim == null ? Double.NaN : scoreRows(sim.rows, sim.cleared, sim.landingHeight);
    }

    public static List<Ending> rankedEndings(TetrisGame g, int topK) {
        int kinds = TetrisGame.PIECES[TetrisGame.kindIndex(g.kind)].length;
        List<Ending> endings = new ArrayList<>();

        for (int rot = 0; rot < kinds; rot++) {
            int[][] cells = TetrisGame.PIECES[TetrisGame.kindIndex(g.kind)][rot];
            int minC = Integer.MAX_VALUE, maxC = Integer.MIN_VALUE;
            for (int[] cell : cells) {
                minC = Math.min(minC, cell[0]);
                maxC = Math.max(maxC, cell[0]);
            }
            for (int x = -minC; x <= TetrisGame.COLS - 1 - maxC; x++) {
                double score = evaluate(g, rot, x);
                if (!Double.isNaN(score)) {
                    endings.add(new Ending(score, rot, x));
                }
            }
        }

        endings.sort(new Comparator<Ending>() {
            @Override
            public int compare(Ending e1, Ending e2) {
                int cmp = Double.compare(e2.score, e1.score);
                if (cmp != 0) return cmp;
                cmp = Double.compare(Math.abs(e1.x - 4.5), Math.abs(e2.x - 4.5));
                if (cmp != 0) return cmp;
                cmp = Integer.compare(e1.rot, e2.rot);
                if (cmp != 0) return cmp;
                return Integer.compare(e1.x, e2.x);
            }
        });

        return endings.subList(0, Math.min(topK, endings.size()));
    }

    public static List<String> planMoves(TetrisGame g, int targetRot, int targetX) {
        List<String> moves = new ArrayList<>();
        int len = TetrisGame.PIECES[TetrisGame.kindIndex(g.kind)].length;
        int turns = ((targetRot - g.rot) % len + len) % len;
        for (int i = 0; i < turns; i++) {
            moves.add("rotate");
        }
        int dx = targetX - g.x;
        if (dx > 0) {
            for (int i = 0; i < dx; i++) {
                moves.add("right");
            }
        } else if (dx < 0) {
            for (int i = 0; i < -dx; i++) {
                moves.add("left");
            }
        }
        return moves;
    }

    private static int[] rowsToBits(TetrisGame g) {
        int[] rows = new int[TetrisGame.ROWS];
        for (int r = 0; r < TetrisGame.ROWS; r++) {
            for (int c = 0; c < TetrisGame.COLS; c++) {
                if (g.board[r][c] != ' ') {
                    rows[r] |= 1 << c;
                }
            }
        }
        return rows;
    }

    private static int[] heightsFromRows(int[] rows) {
        int[] heights = new int[TetrisGame.COLS];
        for (int c = 0; c < TetrisGame.COLS; c++) {
            heights[c] = TetrisGame.ROWS;
        }
        for (int r = 0; r < TetrisGame.ROWS; r++) {
            for (int c = 0; c < TetrisGame.COLS; c++) {
                if (heights[c] == TetrisGame.ROWS && (rows[r] & (1 << c)) != 0) {
                    heights[c] = r;
                }
            }
        }
        return heights;
    }

    private static Sim dropOn(int[] rows, int[] heights, char kind, int rot, int x) {
        int[][] cells = TetrisGame.PIECES[TetrisGame.kindIndex(kind)][rot];
        int y = TetrisGame.ROWS;
        for (int[] cell : cells) {
            int cx = cell[0], cy = cell[1];
            int col = x + cx;
            if (col < 0 || col >= TetrisGame.COLS) return null;
            int limit = heights[col] - 1 - cy;
            y = Math.min(y, limit);
        }
        if (y < 0) return null;

        int[] newRows = rows.clone();
        int[] landingRows = new int[cells.length];
        for (int i = 0; i < cells.length; i++) {
            int cx = cells[i][0], cy = cells[i][1];
            int nr = y + cy;
            landingRows[i] = nr;
            newRows[nr] |= 1 << (x + cx);
        }

        double landingHeight = TetrisGame.ROWS - (min(landingRows) + max(landingRows)) / 2.0;
        boolean[] clearedFlag = new boolean[TetrisGame.ROWS];
        int cleared = 0;
        for (int nr : landingRows) {
            if (newRows[nr] == FULL && !clearedFlag[nr]) {
                clearedFlag[nr] = true;
                cleared++;
            }
        }

        if (cleared > 0) {
            int[] newRows2 = new int[TetrisGame.ROWS];
            int index = cleared;
            for (int r = 0; r < TetrisGame.ROWS; r++) {
                if (!clearedFlag[r]) {
                    newRows2[index++] = newRows[r];
                }
            }
            newRows = newRows2;
        }

        return new Sim(newRows, cleared, landingHeight);
    }

    private static double scoreRows(int[] rows, int cleared, double landingHeight) {
        int rowTrans = 0;
        for (int r = 0; r < TetrisGame.ROWS; r++) {
            rowTrans += Integer.bitCount((rows[r] ^ (rows[r] << 1)) & ROW_TRANS_MASK);
        }

        int colTrans = Integer.bitCount(rows[0]) + Integer.bitCount(rows[TetrisGame.ROWS - 1]);
        for (int r = 1; r < TetrisGame.ROWS; r++) {
            colTrans += Integer.bitCount(rows[r] ^ rows[r - 1]);
        }

        int seen = 0, holesMask = 0;
        for (int r = 0; r < TetrisGame.ROWS; r++) {
            holesMask |= seen & (~rows[r] & FULL);
            seen |= rows[r];
        }
        int holes = Integer.bitCount(holesMask);

        int[] run = new int[TetrisGame.COLS];
        int wells = 0;
        int topBit = 1 << (TetrisGame.COLS - 1);
        for (int r = 0; r < TetrisGame.ROWS; r++) {
            int empty = ~rows[r] & FULL;
            int leftOk = ((rows[r] << 1) | 1) & FULL;
            int rightOk = (rows[r] >> 1) | topBit;
            int wm = empty & leftOk & rightOk;
            for (int c = 0; c < TetrisGame.COLS; c++) {
                if (((wm >> c) & 1) != 0) {
                    run[c]++;
                    wells += run[c];
                } else {
                    run[c] = 0;
                }
            }
        }

        return W_LANDING * landingHeight + W_ROWS * cleared + W_ROW_TRANS * rowTrans + W_COL_TRANS * colTrans + W_HOLES * holes + W_WELLS * wells;
    }

    private static int min(int[] array) {
        int min = Integer.MAX_VALUE;
        for (int value : array) {
            if (value < min) min = value;
        }
        return min;
    }

    private static int max(int[] array) {
        int max = Integer.MIN_VALUE;
        for (int value : array) {
            if (value > max) max = value;
        }
        return max;
    }

    private static class Sim {
        int[] rows;
        int cleared;
        double landingHeight;

        Sim(int[] rows, int cleared, double landingHeight) {
            this.rows = rows;
            this.cleared = cleared;
            this.landingHeight = landingHeight;
        }
    }
}
