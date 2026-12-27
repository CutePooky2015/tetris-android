package com.pookywu.tetris;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

public class TetrisGame {
    public static final int COLS = 10, ROWS = 20, LOCK_DELAY_MS = 450, MAX_LOCK_RESETS = 8, NEXT_QUEUE_SIZE = 3;
    public static final String KINDS = "IOTSZJL";
    public static final int[][][][] PIECES = {
        { // I
            {{0, 1}, {1, 1}, {2, 1}, {3, 1}},
            {{2, 0}, {2, 1}, {2, 2}, {2, 3}}
        },
        { // O
            {{0, 0}, {1, 0}, {0, 1}, {1, 1}}
        },
        { // T
            {{1, 0}, {0, 1}, {1, 1}, {2, 1}},
            {{1, 0}, {1, 1}, {2, 1}, {1, 2}},
            {{0, 1}, {1, 1}, {2, 1}, {1, 2}},
            {{1, 0}, {0, 1}, {1, 1}, {1, 2}}
        },
        { // S
            {{1, 0}, {2, 0}, {0, 1}, {1, 1}},
            {{1, 0}, {1, 1}, {2, 1}, {2, 2}}
        },
        { // Z
            {{0, 0}, {1, 0}, {1, 1}, {2, 1}},
            {{2, 0}, {1, 1}, {2, 1}, {1, 2}}
        },
        { // J
            {{0, 0}, {0, 1}, {1, 1}, {2, 1}},
            {{1, 0}, {2, 0}, {1, 1}, {1, 2}},
            {{0, 1}, {1, 1}, {2, 1}, {2, 2}},
            {{1, 0}, {1, 1}, {0, 2}, {1, 2}}
        },
        { // L
            {{2, 0}, {0, 1}, {1, 1}, {2, 1}},
            {{1, 0}, {1, 1}, {1, 2}, {2, 2}},
            {{0, 1}, {1, 1}, {2, 1}, {0, 2}},
            {{0, 0}, {1, 0}, {1, 1}, {1, 2}}
        }
    };
    public static final int[] COLORS = {
        0xFF22d3ee, 0xFFfacc15, 0xFFc084fc, 0xFF4ade80, 0xFFf87171, 0xFF60a5fa, 0xFFfb923c
    };
    public static final int[][] KICKS = {
        {0, 0}, {-1, 0}, {1, 0}, {-2, 0}, {2, 0}, {0, -1}, {-1, -1}, {1, -1}
    };

    public char[][] board;
    public int score, lines, level, combo;
    public boolean gameOver;
    public int pieceCount;
    public char holdKind;
    public boolean holdUsed;
    public int[] lastClearedRows;
    public char lastDropKind;
    public int lastDropRot, lastDropX, lastDropStartY, lastDropDist;
    public char[] nextQueue;
    public char kind;
    public int rot, x, y;

    private Random random;
    private List<Character> bag;

    public TetrisGame() {
        this(System.currentTimeMillis());
    }

    public TetrisGame(long seed) {
        setSeed(seed);
        reset();
    }

    public void setSeed(long seed) {
        random = new Random(seed);
    }

    public void reset() {
        board = new char[ROWS][COLS];
        for (char[] row : board) {
            Arrays.fill(row, ' ');
        }
        bag = new LinkedList<>();
        score = 0;
        lines = 0;
        level = 1;
        combo = -1;
        gameOver = false;
        pieceCount = 0;
        holdKind = 0;
        holdUsed = false;
        lastClearedRows = new int[0];
        lastDropKind = 0;
        lastDropRot = lastDropX = lastDropStartY = lastDropDist = 0;
        nextQueue = new char[NEXT_QUEUE_SIZE];
        for (int i = 0; i < NEXT_QUEUE_SIZE; i++) {
            nextQueue[i] = _draw();
        }
        spawn();
    }

    public static int kindIndex(char kind) {
        return KINDS.indexOf(kind);
    }

    private char _draw() {
        if (bag.isEmpty()) {
            for (int i = 0; i < KINDS.length(); i++) {
                bag.add(KINDS.charAt(i));
            }
            Collections.shuffle(bag, random);
        }
        return bag.remove(bag.size() - 1);
    }

    public char popNext() {
        char next = nextQueue[0];
        System.arraycopy(nextQueue, 1, nextQueue, 0, NEXT_QUEUE_SIZE - 1);
        nextQueue[NEXT_QUEUE_SIZE - 1] = _draw();
        return next;
    }

    public void spawn() {
        holdUsed = false;
        placeNew(popNext());
    }

    public void placeNew(char k) {
        kind = k;
        rot = 0;
        x = COLS / 2 - 2;
        y = 0;
        pieceCount++;
        if (collides(_cells(), x, y)) {
            gameOver = true;
        }
    }

    private int[][] _cells() {
        return _cells(kind, rot);
    }

    private int[][] _cells(char k, int r) {
        return PIECES[kindIndex(k)][r];
    }

    public boolean collides(int[][] cells, int ox, int oy) {
        for (int[] cell : cells) {
            int nx = cell[0] + ox;
            int ny = cell[1] + oy;
            if (nx < 0 || nx >= COLS || ny >= ROWS) {
                return true;
            }
            if (ny >= 0 && board[ny][nx] != ' ') {
                return true;
            }
        }
        return false;
    }

    public boolean move(int dx) {
        if (gameOver) {
            return false;
        }
        return _tryMove(dx, 0);
    }

    public boolean rotate(int direction) {
        if (gameOver) {
            return false;
        }
        int len = PIECES[kindIndex(kind)].length;
        int newRot = (rot + direction + len) % len;
        for (int[] kick : KICKS) {
            if (!_fits(kick[0], kick[1], newRot)) {
                continue;
            }
            rot = newRot;
            x += kick[0];
            y += kick[1];
            return true;
        }
        return false;
    }

    public boolean fall() {
        if (gameOver) {
            return false;
        }
        return _tryMove(0, 1);
    }

    private boolean _fits(int dx, int dy, int newRot) {
        return !collides(_cells(kind, newRot), x + dx, y + dy);
    }

    private boolean _tryMove(int dx, int dy) {
        return _tryMove(dx, dy, rot);
    }

    private boolean _tryMove(int dx, int dy, int newRot) {
        if (!_fits(dx, dy, newRot)) {
            return false;
        }
        x += dx;
        y += dy;
        return true;
    }

    public boolean isResting() {
        return !gameOver && collides(_cells(), x, y + 1);
    }

    public boolean softDrop() {
        if (!gameOver && _tryMove(0, 1)) {
            score += 1;
            return true;
        }
        return false;
    }

    public boolean hold() {
        if (gameOver || holdUsed) {
            return false;
        }
        char current = kind;
        if (holdKind == 0) {
            holdKind = current;
            placeNew(popNext());
        } else {
            char h = holdKind;
            placeNew(h);
            holdKind = current;
        }
        holdUsed = true;
        return true;
    }

    private int _clearLines() {
        List<Integer> fullRows = new ArrayList<>();
        for (int r = 0; r < ROWS; r++) {
            boolean full = true;
            for (int c = 0; c < COLS; c++) {
                if (board[r][c] == ' ') {
                    full = false;
                    break;
                }
            }
            if (full) {
                fullRows.add(r);
            }
        }
        int n = fullRows.size();
        lastClearedRows = new int[n];
        for (int i = 0; i < n; i++) {
            lastClearedRows[i] = fullRows.get(i);
        }
        for (int r : fullRows) {
            // 搬移行引用后必须给顶部换一个新数组，避免多行共享同一数组导致写入串行
            System.arraycopy(board, 0, board, 1, r);
            board[0] = new char[COLS];
            Arrays.fill(board[0], ' ');
        }
        if (n > 0) {
            int base = n == 1 ? 10 : n == 2 ? 30 : n == 3 ? 50 : 80 + (n - 4) * 40;
            combo++;
            int comboBonus = combo > 0 ? 5 * combo * level : 0;
            score += base * level + comboBonus;
            lines += n;
            level = lines / 10 + 1;
        } else {
            combo = -1;
        }
        return n;
    }

    public int lock() {
        int[][] cells = _cells();
        for (int[] cell : cells) {
            int nx = cell[0] + x;
            int ny = cell[1] + y;
            if (nx >= 0 && nx < COLS && ny >= 0 && ny < ROWS) {
                board[ny][nx] = kind;
            }
        }
        int cleared = _clearLines();
        spawn();
        return cleared;
    }

    public int[] hardDrop() {
        if (gameOver) {
            return new int[]{0, 0};
        }
        int startY = y;
        int dist = 0;
        while (_fits(0, 1, rot)) {
            y++;
            dist++;
        }
        score += dist * 2 / 10;
        lastDropKind = kind;
        lastDropRot = rot;
        lastDropX = x;
        lastDropStartY = startY;
        lastDropDist = dist;
        int cleared = lock();
        return new int[]{dist, cleared};
    }

    public int ghostY() {
        // 注意：不能用 _fits（它判断的是字段 this.y），这里必须用局部落点 gy 逐格下落
        int gy = y;
        int[][] cells = _cells(kind, rot);
        while (!collides(cells, x, gy + 1)) {
            gy++;
        }
        return gy;
    }

    public int[][] currentCells() {
        int[][] cells = _cells();
        int[][] result = new int[cells.length][2];
        for (int i = 0; i < cells.length; i++) {
            result[i][0] = cells[i][0] + x;
            result[i][1] = cells[i][1] + y;
        }
        return result;
    }

    public int[][] currentCellsFor(int r) {
        int[][] cells = _cells(kind, r);
        int[][] result = new int[cells.length][2];
        for (int i = 0; i < cells.length; i++) {
            result[i][0] = cells[i][0] + x;
            result[i][1] = cells[i][1] + y;
        }
        return result;
    }

    public int[][] cellsFor(int r) {
        return PIECES[kindIndex(kind)][r];
    }
}
