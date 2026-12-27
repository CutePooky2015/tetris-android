package com.pookywu.tetris;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

public class LogicTest {

    public static void main(String[] args) {
        try {
            testInitialState();
            testPieceShapes();
            testSevenBag();
            testMoveBounds();
            testRotateKick();
            testGravityAndResting();
            testSingleLineClear();
            testComboAndReset();
            testTetrisClear();
            testLevelUp();
            testHardDrop();
            testGhostY();
            testHold();
            testGameOver();
            testQuips();
            testHighScores();
            testElTetris();
            testAutoPlaySurvives();
            System.out.println("ALL TESTS PASSED");
        } catch (Throwable t) {
            t.printStackTrace();
            System.exit(1);
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    private static void checkInt(int expected, int actual, String msg) {
        if (expected != actual) {
            throw new AssertionError(msg + ": expected " + expected + ", got " + actual);
        }
    }

    private static void checkEq(Object a, Object b, String msg) {
        if (!a.equals(b)) {
            throw new AssertionError(msg + ": expected " + a + ", got " + b);
        }
    }

    private static void testGhostY() {
        TetrisGame g = new TetrisGame(5L);
        int gy = g.ghostY();
        check(gy > g.y, "ghostY should be below current y, gy=" + gy);
        int[] res = g.hardDrop();
        checkInt(gy, res[0], "ghostY should equal hard drop distance from spawn");

        // 有堆叠与空洞时，幽灵落点也必须有限且与硬降距离一致
        g.reset();
        for (int c = 0; c < 7; c++) {
            g.board[19][c] = 'L';
        }
        for (int r = 16; r <= 19; r++) {
            g.board[r][2] = 'J';
        }
        g.kind = 'T';
        g.rot = 0;
        g.x = 0;
        g.y = 0;
        int gy2 = g.ghostY();
        check(gy2 >= 0 && gy2 <= TetrisGame.ROWS, "ghostY out of range: " + gy2);
        g.hardDrop();
        checkInt(gy2, g.lastDropDist, "ghostY should match hard drop distance with stack");
    }

    private static void testInitialState() {
        TetrisGame g = new TetrisGame(42L);
        checkInt(0, g.score, "score should be 0");
        checkInt(0, g.lines, "lines should be 0");
        checkInt(1, g.level, "level should be 1");
        checkInt(-1, g.combo, "combo should be -1");
        check(!g.gameOver, "gameOver should be false");
        checkInt(1, g.pieceCount, "pieceCount should be 1");
        checkInt(0, g.holdKind, "holdKind should be 0");
        check(!g.holdUsed, "holdUsed should be false");
        checkInt(3, g.nextQueue.length, "nextQueue length should be 3");
        for (int r = 0; r < TetrisGame.ROWS; r++) {
            for (int c = 0; c < TetrisGame.COLS; c++) {
                checkEq(' ', g.board[r][c], "board should be empty");
            }
        }
        check(TetrisGame.KINDS.indexOf(g.kind) != -1, "kind should be in KINDS");
        for (char c : g.nextQueue) {
            check(TetrisGame.KINDS.indexOf(c) != -1, "nextQueue should contain valid kinds");
        }
    }

    private static void testPieceShapes() {
        for (char kind : TetrisGame.KINDS.toCharArray()) {
            int kindIndex = TetrisGame.kindIndex(kind);
            int rotations = TetrisGame.PIECES[kindIndex].length;
            for (int rot = 0; rot < rotations; rot++) {
                int cells = TetrisGame.PIECES[kindIndex][rot].length;
                checkInt(4, cells, "Each rotation should have exactly 4 cells");
            }
        }
        checkInt(2, TetrisGame.PIECES[TetrisGame.kindIndex('I')].length, "I should have 2 rotations");
        checkInt(1, TetrisGame.PIECES[TetrisGame.kindIndex('O')].length, "O should have 1 rotation");
        checkInt(4, TetrisGame.PIECES[TetrisGame.kindIndex('T')].length, "T should have 4 rotations");
        checkInt(2, TetrisGame.PIECES[TetrisGame.kindIndex('S')].length, "S should have 2 rotations");
        checkInt(2, TetrisGame.PIECES[TetrisGame.kindIndex('Z')].length, "Z should have 2 rotations");
        checkInt(4, TetrisGame.PIECES[TetrisGame.kindIndex('J')].length, "J should have 4 rotations");
        checkInt(4, TetrisGame.PIECES[TetrisGame.kindIndex('L')].length, "L should have 4 rotations");
    }

    private static void testSevenBag() {
        TetrisGame g = new TetrisGame(7L);
        char[] firstBag = new char[7];
        char[] secondBag = new char[7];
        // 当前方块 + 接下来 6 个 popNext 恰好构成第一袋
        firstBag[0] = g.kind;
        for (int i = 1; i < 7; i++) {
            firstBag[i] = g.popNext();
        }
        for (int i = 0; i < 7; i++) {
            secondBag[i] = g.popNext();
        }
        Arrays.sort(firstBag);
        Arrays.sort(secondBag);
        checkEq("IJLOSTZ", new String(firstBag), "First bag should be a permutation of IJLOSTZ");
        checkEq("IJLOSTZ", new String(secondBag), "Second bag should be a permutation of IJLOSTZ");
        for (int i = 0; i < 6; i++) {
            check(firstBag[i] != firstBag[i + 1], "First bag should not have consecutive duplicates");
            check(secondBag[i] != secondBag[i + 1], "Second bag should not have consecutive duplicates");
        }
    }

    private static void testMoveBounds() {
        TetrisGame g = new TetrisGame(1L);
        int kindIndex = TetrisGame.kindIndex(g.kind);
        int[][] rot0Cells = TetrisGame.PIECES[kindIndex][0];
        int minCx = TetrisGame.COLS;
        int maxCx = 0;
        for (int[] cell : rot0Cells) {
            minCx = Math.min(minCx, cell[0]);
            maxCx = Math.max(maxCx, cell[0]);
        }
        while (g.move(-1)) {}
        checkInt(-minCx, g.x, "x should be at left bound");
        while (g.move(1)) {}
        checkInt(TetrisGame.COLS - 1 - maxCx, g.x, "x should be at right bound");
    }

    private static void testRotateKick() {
        TetrisGame g = new TetrisGame(3L);
        g.kind = 'I';
        g.rot = 1;
        g.x = 7;
        g.y = 0;
        check(g.rotate(1), "rotate should return true");
        checkInt(0, g.rot, "rot should be 0 after rotation");
        checkInt(6, g.x, "x should be 6 after rotation");
    }

    private static void testGravityAndResting() {
        TetrisGame g = new TetrisGame(5L);
        while (g.fall()) {}
        check(g.isResting(), "isResting should be true");
        check(g.y > 0, "y should be > 0 at resting position");
        check(!g.fall(), "fall should return false after resting");
    }

    private static void testSingleLineClear() {
        TetrisGame g = new TetrisGame(9L);
        for (int c = 4; c <= 9; c++) {
            g.board[19][c] = 'J';
        }
        g.kind = 'I';
        g.rot = 0;
        g.x = 0;
        g.y = 18;
        int cleared = g.lock();
        checkInt(1, cleared, "cleared should be 1");
        checkInt(10, g.score, "score should be 10");
        checkInt(1, g.lines, "lines should be 1");
        checkInt(1, g.level, "level should be 1");
        checkInt(0, g.combo, "combo should be 0");
        checkInt(1, g.lastClearedRows.length, "lastClearedRows should have 1 element");
        checkInt(19, g.lastClearedRows[0], "lastClearedRows should contain 19");
        for (int c = 0; c < TetrisGame.COLS; c++) {
            checkEq(' ', g.board[19][c], "row 19 should be empty");
        }
    }

    private static void testComboAndReset() {
        TetrisGame g = new TetrisGame(9L);
        for (int c = 4; c <= 9; c++) {
            g.board[19][c] = 'J';
        }
        g.kind = 'I';
        g.rot = 0;
        g.x = 0;
        g.y = 18;
        int cleared = g.lock();
        checkInt(1, cleared, "cleared should be 1");
        checkInt(10, g.score, "score should be 10");
        checkInt(1, g.lines, "lines should be 1");
        checkInt(1, g.level, "level should be 1");
        checkInt(0, g.combo, "combo should be 0");

        for (int c = 4; c <= 9; c++) {
            g.board[19][c] = 'J';
        }
        g.kind = 'I';
        g.rot = 0;
        g.x = 0;
        g.y = 18;
        cleared = g.lock();
        checkInt(1, cleared, "cleared should be 1");
        checkInt(25, g.score, "score should be 25");
        checkInt(2, g.lines, "lines should be 2");
        checkInt(1, g.combo, "combo should be 1");

        g.kind = 'O';
        g.rot = 0;
        g.x = 0;
        g.y = 18;
        cleared = g.lock();
        checkInt(0, cleared, "cleared should be 0");
        checkInt(-1, g.combo, "combo should be -1");
    }

    private static void testTetrisClear() {
        TetrisGame g = new TetrisGame(11L);
        for (int r = 16; r <= 19; r++) {
            for (int c = 0; c < TetrisGame.COLS; c++) {
                if (c != 4) {
                    g.board[r][c] = 'L';
                }
            }
        }
        g.kind = 'I';
        g.rot = 1;
        g.x = 2;
        g.y = 16;
        int cleared = g.lock();
        checkInt(4, cleared, "cleared should be 4");
        checkInt(80, g.score, "score should be 80");
        checkInt(4, g.lines, "lines should be 4");
        checkInt(1, g.level, "level should be 1");
        checkInt(4, g.lastClearedRows.length, "lastClearedRows should have 4 elements");
        for (int r = 16; r <= 19; r++) {
            for (int c = 0; c < TetrisGame.COLS; c++) {
                checkEq(' ', g.board[r][c], "rows 16-19 should be empty");
            }
        }
    }

    private static void testLevelUp() {
        TetrisGame g = new TetrisGame(13L);
        g.lines = 9;
        g.level = 1;
        for (int c = 4; c <= 9; c++) {
            g.board[19][c] = 'J';
        }
        g.kind = 'I';
        g.rot = 0;
        g.x = 0;
        g.y = 18;
        int cleared = g.lock();
        checkInt(1, cleared, "cleared should be 1");
        checkInt(10, g.score, "score should be 10");
        checkInt(10, g.lines, "lines should be 10");
        checkInt(2, g.level, "level should be 2");
    }

    private static void testHardDrop() {
        TetrisGame g = new TetrisGame(17L);
        char k = g.kind;
        int[] res = g.hardDrop();
        checkInt(res[0], g.lastDropDist, "lastDropDist should match hardDrop result");
        checkInt(0, g.lastDropStartY, "lastDropStartY should be 0");
        checkEq(k, g.lastDropKind, "lastDropKind should match kind");
        checkInt(res[0] * 2 / 10, g.score, "score should be 2/10 of lastDropDist");
        checkInt(2, g.pieceCount, "pieceCount should be 2");
        check(!g.gameOver, "gameOver should be false");
    }

    private static void testHold() {
        TetrisGame g = new TetrisGame(19L);
        char k0 = g.kind;
        char k1 = g.nextQueue[0];
        check(g.hold(), "hold should return true");
        checkEq(k0, g.holdKind, "holdKind should match original kind");
        checkEq(k1, g.kind, "kind should match nextQueue[0]");
        check(g.holdUsed, "holdUsed should be true");
        checkInt(2, g.pieceCount, "pieceCount should be 2");
        check(!g.hold(), "hold should return false after first use");
        g.hardDrop();
        check(!g.holdUsed, "holdUsed should be false after hardDrop");
        char before = g.kind;
        check(g.hold(), "hold should return true after reset");
        checkEq(k0, g.kind, "kind should match original kind after reset");
        checkEq(before, g.holdKind, "holdKind should match before after reset");
        checkInt(4, g.pieceCount, "pieceCount should be 4");
    }

    private static void testGameOver() {
        TetrisGame g = new TetrisGame(23L);
        for (int c = 0; c < TetrisGame.COLS; c++) {
            g.board[0][c] = 'X';
            g.board[1][c] = 'X';
        }
        g.spawn();
        check(g.gameOver, "gameOver should be true");
        check(!g.move(1), "move should return false");
        check(!g.rotate(1), "rotate should return false");
        check(!g.fall(), "fall should return false");
    }

    private static void testQuips() {
        Quips q = new Quips(new Random(1));
        String lastQuip = null;
        String quip;
        for (int i = 0; i < 30; i++) {
            quip = q.lineQuip(1, 0);
            check(Arrays.asList("单行消除，稳扎稳打！", "稳稳的一行，节奏不错！", "小步快跑，先消一行！", "一行的快乐，也很实在。").contains(quip), "lineQuip(1, 0) should be one of the expected quips");
            check(lastQuip == null || !quip.equals(lastQuip), "lineQuip(1, 0) should not repeat consecutively");
            lastQuip = quip;
        }
        quip = q.lineQuip(2, 2);
        check(quip.contains("x3") || quip.contains("3 连击"), "lineQuip(2, 2) should contain 'x3' or '3 连击'");
        quip = q.gameOverQuip(6000);
        check(Arrays.asList("5000+ 高分收场，太强了！", "这分数，值得炫耀一下！").contains(quip), "gameOverQuip(6000) should be one of the expected quips");
        quip = q.gameOverQuip(1600);
        check(Arrays.asList("分数不错，下次冲更高！", "稳稳上分，表现很棒！").contains(quip), "gameOverQuip(1600) should be one of the expected quips");
        quip = q.gameOverQuip(350);
        check(Arrays.asList("稳中有进，继续加油！", "手感渐佳，再来一局！").contains(quip), "gameOverQuip(350) should be one of the expected quips");
        quip = q.gameOverQuip(10);
        check(Arrays.asList("新手上路，再来一局！", "别灰心，下一局更精彩！").contains(quip), "gameOverQuip(10) should be one of the expected quips");
    }

    private static void testHighScores() throws IOException {
        File f = new File(System.getProperty("java.io.tmpdir"), "tetris_test_high_" + System.nanoTime() + ".json");
        HighScores.Record record = HighScores.load(f);
        checkInt(0, record.best, "best should be 0");
        checkEq("", record.at, "at should be empty");
        HighScores.save(f, 390, "2026-12-26 21:56");
        record = HighScores.load(f);
        checkInt(390, record.best, "best should be 390");
        checkEq("2026-12-26 21:56", record.at, "at should match saved timestamp");
        HighScores.save(f, 0, "x");
        record = HighScores.load(f);
        checkInt(0, record.best, "best should be 0");
        checkEq("", record.at, "at should be empty");
        try (FileOutputStream fos = new FileOutputStream(f);
             OutputStreamWriter osw = new OutputStreamWriter(fos, "UTF-8");
             PrintWriter pw = new PrintWriter(osw)) {
            pw.println("{\"best\":123}");
        }
        record = HighScores.load(f);
        checkInt(123, record.best, "best should be 123");
        check(record.at.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"), "at should match timestamp pattern");
        check(HighScores.nowStamp().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"), "nowStamp should match timestamp pattern");
        f.delete();
    }

    private static void testElTetris() {
        TetrisGame g = new TetrisGame(7L);
        List<ElTetris.Ending> top = ElTetris.rankedEndings(g, 3);
        check(!top.isEmpty(), "rankedEndings should not be empty");
        check(top.size() <= 3, "rankedEndings size should be <= 3");
        for (int i = 1; i < top.size(); i++) {
            check(top.get(i - 1).score >= top.get(i).score, "rankedEndings should be sorted by score");
        }
        ElTetris.Ending e = top.get(0);
        double eval = ElTetris.evaluate(g, e.rot, e.x);
        check(Math.abs(eval - e.score) < 1e-9, "evaluate should match score");
    }

    private static void testAutoPlaySurvives() {
        TetrisGame g = new TetrisGame(123L);
        int pieces = 0;
        while (!g.gameOver && pieces < 60) {
            List<ElTetris.Ending> best = ElTetris.rankedEndings(g, 1);
            if (best.isEmpty()) break;
            ElTetris.Ending e = best.get(0);
            List<String> ops = ElTetris.planMoves(g, e.rot, e.x);
            for (String op : ops) {
                if ("rotate".equals(op)) g.rotate(1);
                else if ("left".equals(op)) g.move(-1);
                else if ("right".equals(op)) g.move(1);
            }
            g.hardDrop();
            pieces++;
        }
        check(!g.gameOver, "gameOver should be false");
        checkInt(60, pieces, "pieces should be 60");
        check(g.score > 0, "score should be > 0");
        check(g.lines > 0, "lines should be > 0");
        System.out.println("auto-play: pieces=" + pieces + " score=" + g.score + " lines=" + g.lines + " level=" + g.level);
    }
}
