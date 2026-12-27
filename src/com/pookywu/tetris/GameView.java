package com.pookywu.tetris;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

public class GameView extends View {
    private static final int TICK_MS = 40;
    private static final int AI_STEP_MS = 45;
    private static final int FLASH_MS = 160;
    private static final int TRAIL_MS = 120;
    private static final int LONG_PRESS_MS = 350;
    private static final float TAP_SLOP = 16f;
    private static final float SWIPE_STEP = Layout.CELL * 0.7f;
    private static final float HARD_SWIPE = Layout.CELL * 0.9f;

    public static final String VERSION = "1.3.0";
    /** 在线隐私政策地址（与仓库 docs/privacy-policy.md 一致，GitHub Pages 托管）。 */
    public static final String PRIVACY_URL = "https://cutepooky2015.github.io/tetris-android/privacy-policy.html";

    public static final class Trail {
        public float x0, y0, x1, y1;
        public int color;
    }

    TetrisGame game;
    boolean showingStart = true;
    boolean autoPlay, paused;
    int seenPiece, gravAcc, restAcc, restResets, opAcc;
    List<String> aiPlan;
    int[] flashRows = new int[0];
    long flashUntil;
    List<Trail> trailRects = new ArrayList<>();
    long trailUntil;
    final ArrayDeque<String> comments = new ArrayDeque<>();
    int commentCount;
    int highScore;
    String highAt = "";
    String confirmAction;
    boolean pausedBeforeDialog;
    String noticeText = "";
    long noticeUntil;
    final SoundFx sound = new SoundFx();
    final Quips quips = new Quips();
    File highFile;
    File privacyFile;
    boolean privacyDialog;
    private Runnable exitListener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean resumed = false, released = false;
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (!resumed || released) return;
            tick();
            handler.postDelayed(this, TICK_MS);
        }
    };
    private Vibrator vibrator;
    private boolean gestureActive, moved, longPressFired, consumed;
    float downX, downY, lastStepX;
    private final Runnable longPressRunnable = new Runnable() {
        @Override
        public void run() {
            if (gestureActive && !moved && !longPressFired && !consumed) {
                longPressFired = true;
                consumed = true;
                manualHold();
            }
        }
    };

    public GameView(Context context) {
        super(context);
        setBackgroundColor(Layout.BG);
        game = new TetrisGame();
        trailRects = new ArrayList<>();
        aiPlan = new ArrayList<>();
        vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        highFile = new File(context.getFilesDir(), "highscore.json");
        HighScores.Record record = HighScores.load(highFile);
        if (record != null) {
            highScore = record.best;
            highAt = record.at;
        }
        privacyFile = new File(context.getFilesDir(), "privacy_ok.txt");
        privacyDialog = !privacyFile.exists();
        onNewPiece();
    }

    public void setExitListener(Runnable listener) {
        this.exitListener = listener;
    }

    public void onHostResume() {
        resumed = true;
        handler.removeCallbacks(tickRunnable);
        handler.postDelayed(tickRunnable, TICK_MS);
    }

    public void onHostPause() {
        resumed = false;
        handler.removeCallbacks(tickRunnable);
        handler.removeCallbacks(longPressRunnable);
        resetGesture();
        if (!showingStart && !game.gameOver && !paused) {
            paused = true;
        }
        saveHigh();
        invalidate();
    }

    public void onHostDestroy() {
        released = true;
        resumed = false;
        handler.removeCallbacksAndMessages(null);
        sound.release();
    }

    public boolean handleBack() {
        if (privacyDialog) {
            // 隐私弹窗未处理时按返回键，等同「不同意并退出」
            exitApp();
            return true;
        }
        if (showingStart) {
            // 启动页按返回键：直接退出应用
            exitApp();
            return true;
        }
        if (confirmAction != null) {
            confirmCancel();
            return true;
        }
        openConfirm("exit");
        return true;
    }

    /** 启动页点「开始游戏」：进入游戏画面并开始计时。 */
    private void startGame() {
        if (!showingStart) return;
        showingStart = false;
        paused = false;
        autoPlay = false;
        confirmAction = null;
        game.reset();
        flashRows = new int[0];
        flashUntil = 0;
        trailRects.clear();
        trailUntil = 0;
        aiPlan.clear();
        onNewPiece();
        vibrate(20);
        invalidate();
    }

    /** 启动页点「退出游戏」或按返回键：关闭界面。 */
    private void exitApp() {
        if (exitListener != null) {
            exitListener.run();
        } else if (getContext() instanceof Activity) {
            ((Activity) getContext()).finish();
        }
    }

    /** 首次启动隐私弹窗：点「同意并继续」，记录同意标志（本地文件），之后启动不再弹出。 */
    private void acceptPrivacy() {
        privacyDialog = false;
        try {
            FileOutputStream fos = new FileOutputStream(privacyFile);
            try {
                fos.write('1');
            } finally {
                fos.close();
            }
        } catch (Exception e) {
            // 写标志失败不阻塞使用
        }
        vibrate(20);
        invalidate();
    }

    /** 用系统浏览器打开在线《隐私政策》。 */
    private void openPrivacyPolicy() {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(getContext(), "未找到浏览器，请访问 " + PRIVACY_URL, Toast.LENGTH_LONG).show();
        }
    }

    private void tick() {
        if (showingStart) return;
        syncPiece();
        long now = SystemClock.uptimeMillis();
        boolean dirty = false;
        if (noticeUntil != 0 && now >= noticeUntil) {
            noticeUntil = 0;
            noticeText = "";
            dirty = true;
        }
        if (!paused && !game.gameOver) {
            if (flashUntil != 0 && now >= flashUntil) {
                flashRows = new int[0];
                flashUntil = 0;
            }
            if (trailUntil != 0 && now >= trailUntil) {
                trailRects.clear();
                trailUntil = 0;
            }
            if (autoPlay) {
                stepAuto();
            } else {
                stepGravity();
            }
            dirty = true;
        }
        if (dirty) {
            invalidate();
        }
    }

    private void stepGravity() {
        int interval = Math.max(90, 560 - (game.level - 1) * 45);
        gravAcc += TICK_MS;
        if (gravAcc >= interval) {
            gravAcc = 0;
            if (game.fall()) {
                restAcc = 0;
            }
        }
        if (game.isResting()) {
            restAcc += TICK_MS;
            if (restAcc >= TetrisGame.LOCK_DELAY_MS) {
                int cleared = game.lock();
                afterLock(0, cleared, false);
            }
        } else {
            restAcc = 0;
        }
    }

    private void stepAuto() {
        if (!aiPlan.isEmpty()) {
            opAcc += TICK_MS;
            if (opAcc < AI_STEP_MS) return;
            opAcc = 0;
            String op = aiPlan.remove(0);
            if ("rotate".equals(op)) {
                game.rotate(1);
            } else if ("left".equals(op)) {
                game.move(-1);
            } else if ("right".equals(op)) {
                game.move(1);
            } else if ("hard".equals(op)) {
                sound.play("drop");
                int[] res = game.hardDrop();
                afterLock(res[0], res[1], true);
            }
            return;
        }
        List<ElTetris.Ending> best = ElTetris.rankedEndings(game, 1);
        if (best != null && !best.isEmpty()) {
            aiPlan.clear();
            aiPlan.addAll(ElTetris.planMoves(game, best.get(0).rot, best.get(0).x));
            aiPlan.add("hard");
        }
    }

    public void onNewPiece() {
        seenPiece = game.pieceCount;
        gravAcc = restAcc = restResets = opAcc = 0;
        aiPlan.clear();
    }

    private void syncPiece() {
        if (game.pieceCount != seenPiece) {
            onNewPiece();
        }
    }

    private void afterLock(int dist, int cleared, boolean silentLock) {
        restAcc = 0;
        gravAcc = 0;
        if (cleared > 0) {
            flashRows = game.lastClearedRows == null ? new int[0] : game.lastClearedRows.clone();
            flashUntil = SystemClock.uptimeMillis() + FLASH_MS;
            sound.play(cleared >= 4 ? "tetris" : "clear");
            vibrate(cleared >= 4 ? 45 : 30);
            addComment(quips.lineQuip(cleared, game.combo));
        } else if (!silentLock && !game.gameOver) {
            sound.play("lock");
            vibrate(12);
        }
        if (game.score > highScore) {
            highScore = game.score;
            highAt = HighScores.nowStamp();
            saveHigh();
        }
        if (game.gameOver) {
            sound.play("over");
            vibrate(90);
            addComment(quips.gameOverQuip(game.score));
        }
        syncPiece();
    }

    private void addComment(String text) {
        comments.addLast(text);
        while (comments.size() > 3) {
            comments.removeFirst();
        }
        commentCount++;
        sound.play("comment");
    }

    private void saveHigh() {
        HighScores.save(highFile, highScore, highAt);
    }

    /** 自动演示期间玩家一旦手动操作，立刻接管为手动模式。 */
    private void takeOverFromAuto() {
        autoPlay = false;
        aiPlan.clear();
        opAcc = 0;
        invalidate();
    }

    private void manualMove(int dx) {
        if (showingStart || paused || game.gameOver || confirmAction != null) return;
        if (autoPlay) takeOverFromAuto();
        boolean refreshed = false;
        if (game.move(dx)) {
            sound.play("move");
            vibrate(10);
            refreshed = true;
        }
        afterManual(refreshed);
    }

    private void manualRotate() {
        if (showingStart || paused || game.gameOver || confirmAction != null) return;
        if (autoPlay) takeOverFromAuto();
        boolean refreshed = false;
        if (game.rotate(1)) {
            sound.play("rotate");
            vibrate(14);
            refreshed = true;
        }
        afterManual(refreshed);
    }

    private void manualHold() {
        if (showingStart || paused || game.gameOver || confirmAction != null) return;
        if (autoPlay) takeOverFromAuto();
        if (game.hold()) {
            sound.play("hold");
            vibrate(18);
            onNewPiece();
            invalidate();
        }
    }

    private void manualHard() {
        if (showingStart || paused || game.gameOver || confirmAction != null) return;
        if (autoPlay) takeOverFromAuto();
        int[] res = game.hardDrop();
        int dist = res[0], cleared = res[1];
        if (dist >= 3) {
            trailRects = buildTrail(game.lastDropKind, game.lastDropRot, game.lastDropX, game.lastDropStartY, game.lastDropDist);
            trailUntil = SystemClock.uptimeMillis() + TRAIL_MS;
        }
        sound.play("drop");
        vibrate(24);
        afterLock(dist, cleared, true);
        invalidate();
    }

    private void afterManual(boolean refreshed) {
        if (refreshed && game.isResting() && restResets < TetrisGame.MAX_LOCK_RESETS) {
            restAcc = 0;
            restResets++;
        }
        syncPiece();
        invalidate();
    }

    private List<Trail> buildTrail(char kind, int rot, int x, int startY, int dist) {
        int[][] cells = TetrisGame.PIECES[TetrisGame.kindIndex(kind)][rot];
        int color = TetrisGame.COLORS[TetrisGame.kindIndex(kind)];
        List<Trail> rects = new ArrayList<>();
        for (int[] cell : cells) {
            int cx = cell[0], cy = cell[1];
            int col = x + cx;
            if (col < 0 || col >= TetrisGame.COLS) continue;
            int top = Math.max(0, startY + cy);
            int bottom = Math.min(TetrisGame.ROWS - 1, startY + cy + dist);
            if (bottom - top < 1) continue;
            float x0 = Layout.PAD + col * Layout.CELL;
            Trail t = new Trail();
            t.x0 = x0 + 3;
            t.y0 = Layout.PAD + top * Layout.CELL + 3;
            t.x1 = x0 + Layout.CELL - 3;
            t.y1 = Layout.PAD + bottom * Layout.CELL + Layout.CELL - 3;
            t.color = color;
            rects.add(t);
        }
        return rects;
    }

    private void performButton(int btn) {
        switch (btn) {
            case Layout.BTN_LEFT:
                manualMove(-1);
                break;
            case Layout.BTN_RIGHT:
                manualMove(1);
                break;
            case Layout.BTN_ROTATE:
                manualRotate();
                break;
            case Layout.BTN_HOLD:
                manualHold();
                break;
            case Layout.BTN_HARD:
                manualHard();
                break;
            case Layout.BTN_AUTO:
                toggleAuto();
                break;
            case Layout.BTN_PAUSE:
                togglePause();
                break;
            case Layout.BTN_MUTE:
                sound.toggleMute();
                vibrate(12);
                break;
            case Layout.BTN_RESTART:
                restart();
                break;
            case Layout.BTN_CLEAR_HIGH:
                requestClearHigh();
                break;
        }
        invalidate();
    }

    private void toggleAuto() {
        if (confirmAction != null) return;
        autoPlay = !autoPlay;
        paused = false;
        aiPlan.clear();
        opAcc = gravAcc = restAcc = restResets = 0;
        vibrate(16);
        invalidate();
    }

    private void togglePause() {
        if (confirmAction != null) return;
        if (!game.gameOver) {
            paused = !paused;
            vibrate(16);
            invalidate();
        }
    }

    private void restart() {
        if (confirmAction != null) return;
        game.reset();
        paused = false;
        autoPlay = false;
        flashRows = new int[0];
        flashUntil = 0;
        trailRects.clear();
        trailUntil = 0;
        aiPlan.clear();
        onNewPiece();
        vibrate(24);
        invalidate();
    }

    private void requestClearHigh() {
        if (confirmAction != null) return;
        if (highScore <= 0) {
            showNotice("最高分已是 0");
            return;
        }
        openConfirm("clear_high");
    }

    private void openConfirm(String action) {
        if (confirmAction != null) return;
        confirmAction = action;
        pausedBeforeDialog = paused;
        paused = true;
        vibrate(18);
        invalidate();
    }

    private void confirmYes() {
        String action = confirmAction;
        if (action == null) return;
        if ("exit".equals(action)) {
            confirmAction = null;
            if (exitListener != null) {
                exitListener.run();
            } else if (getContext() instanceof Activity) {
                ((Activity) getContext()).finish();
            }
            return;
        }
        confirmAction = null;
        highScore = 0;
        highAt = "";
        saveHigh();
        paused = pausedBeforeDialog;
        showNotice("最高分已清除");
    }

    private void confirmCancel() {
        if (confirmAction == null) return;
        confirmAction = null;
        paused = pausedBeforeDialog;
        invalidate();
    }

    private void showNotice(String text) {
        noticeText = text;
        noticeUntil = SystemClock.uptimeMillis() + 1600;
        invalidate();
    }

    private void vibrate(long ms) {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(ms);
            }
        } catch (Throwable ignored) {
        }
    }

    private float toLogicalX(float px) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return 0;
        float s = Math.min(w / Layout.W, h / Layout.H);
        float ox = (w - Layout.W * s) / 2f;
        return (px - ox) / s;
    }

    private float toLogicalY(float py) {
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return 0;
        float s = Math.min(w / Layout.W, h / Layout.H);
        float oy = (h - Layout.H * s) / 2f;
        return (py - oy) / s;
    }

    private void resetGesture() {
        gestureActive = false;
        moved = false;
        longPressFired = false;
        consumed = false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        float lx = toLogicalX(ev.getX()), ly = toLogicalY(ev.getY());
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                resetGesture();
                downX = lx;
                downY = ly;
                lastStepX = lx;
                if (privacyDialog) {
                    if (Layout.inRect(lx, ly, Layout.PRIVACY_AGREE)) {
                        acceptPrivacy();
                    } else if (Layout.inRect(lx, ly, Layout.PRIVACY_DISAGREE)) {
                        exitApp();
                    } else if (Layout.inRect(lx, ly, Layout.PRIVACY_LINK)) {
                        openPrivacyPolicy();
                    }
                    return true;
                }
                if (showingStart) {
                    if (Layout.inRect(lx, ly, Layout.START_PRIVACY)) {
                        openPrivacyPolicy();
                    } else if (Layout.inRect(lx, ly, Layout.START_BTN)) {
                        startGame();
                    } else if (Layout.inRect(lx, ly, Layout.QUIT_BTN)) {
                        exitApp();
                    }
                    return true;
                }
                if (confirmAction != null) {
                    if (Layout.inRect(lx, ly, Layout.DIALOG_YES)) {
                        confirmYes();
                    } else if (Layout.inRect(lx, ly, Layout.DIALOG_NO)) {
                        confirmCancel();
                    }
                    return true;
                }
                int btn = Layout.hitButton(lx, ly);
                if (btn >= 0) {
                    performButton(btn);
                    return true;
                }
                // 除底部按钮与对话框外，整个画布（棋盘、面板、空白区）都支持手势，不再依赖单指 pointerId
                gestureActive = true;
                handler.postDelayed(longPressRunnable, LONG_PRESS_MS);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!gestureActive || longPressFired) return true;
                lx = toLogicalX(ev.getX());
                ly = toLogicalY(ev.getY());
                float dxTotal = lx - downX, dyTotal = ly - downY;
                if (!moved && Math.hypot(dxTotal, dyTotal) > TAP_SLOP) {
                    moved = true;
                    handler.removeCallbacks(longPressRunnable);
                }
                if (consumed) return true;
                if (Math.abs(dxTotal) >= Math.abs(dyTotal)) {
                    while (lx - lastStepX >= SWIPE_STEP) {
                        lastStepX += SWIPE_STEP;
                        manualMove(1);
                    }
                    while (lastStepX - lx >= SWIPE_STEP) {
                        lastStepX -= SWIPE_STEP;
                        manualMove(-1);
                    }
                } else if (dyTotal > HARD_SWIPE) {
                    consumed = true;
                    manualHard();
                }
                return true;
            case MotionEvent.ACTION_UP:
                handler.removeCallbacks(longPressRunnable);
                if (gestureActive) {
                    if (!moved && !longPressFired && !consumed) {
                        manualRotate();
                    }
                    resetGesture();
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                // 多指时保守地取消当前手势，避免误触
                handler.removeCallbacks(longPressRunnable);
                resetGesture();
                invalidate();
                return true;
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(longPressRunnable);
                resetGesture();
                invalidate();
                return true;
            default:
                return true;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth(), h = getHeight();
        canvas.drawColor(Layout.BG);
        float scale = Math.min(w / Layout.W, h / Layout.H);
        float ox = (w - Layout.W * scale) / 2f, oy = (h - Layout.H * scale) / 2f;
        canvas.save();
        canvas.translate(ox, oy);
        canvas.scale(scale, scale);
        if (showingStart) {
            StartRenderer.draw(canvas, this);
        } else {
            Renderer.draw(canvas, this);
        }
        if (privacyDialog) {
            OverlayRenderer.drawPrivacyDialog(canvas);
        }
        canvas.restore();
    }
}
