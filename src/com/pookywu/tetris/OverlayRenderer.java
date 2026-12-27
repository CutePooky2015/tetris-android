package com.pookywu.tetris;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import java.util.Iterator;

public final class OverlayRenderer {
    private OverlayRenderer() {}

    public static void drawFooterRight(Canvas canvas, Paint p, GameView v) {
        float x0 = 348f;
        setText(p, 12f, Layout.MUTED, true, false, Paint.Align.LEFT);
        canvas.drawText("游戏点评", x0, topBaseline(p, 730f), p);

        if (v.comments.isEmpty()) {
            setText(p, 12f, Layout.DIM, false, false, Paint.Align.LEFT);
            canvas.drawText("（消行或结束时自动点评）", x0, topBaseline(p, 756f), p);
        } else {
            Iterator<String> it = v.comments.descendingIterator();
            int idx = 0;
            while (it.hasNext() && idx < 3) {
                String text = it.next();
                if (text != null && text.length() > 14) {
                    text = text.substring(0, 13) + "…";
                }
                setText(p, 13f, idx == 0 ? Layout.TEXT : Layout.COMMENT_OLD, idx == 0, false, Paint.Align.LEFT);
                canvas.drawText(text, x0, topBaseline(p, 756f + idx * 28f), p);
                idx++;
            }
        }

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.GRID);
        canvas.drawLine(x0, 834f, x0 + 200f, 834f, p);

        setText(p, 10.5f, Layout.MUTED, true, false, Paint.Align.LEFT);
        canvas.drawText("本局数据", x0, topBaseline(p, 848f), p);

        setText(p, 12f, Layout.SUB, false, false, Paint.Align.LEFT);
        canvas.drawText("已落块 " + v.game.pieceCount + " · 点评 " + v.commentCount + " 条", x0, topBaseline(p, 866f), p);

        setText(p, 10.5f, Layout.DIM, false, false, Paint.Align.LEFT);
        canvas.drawText("自动策略 El-Tetris · 离线运行", x0, topBaseline(p, 886f), p);

        setText(p, 14f, v.autoPlay ? Layout.GREEN : Layout.TEXT, true, false, Paint.Align.LEFT);
        canvas.drawText(v.autoPlay ? "自动演示 · El-Tetris" : "手动操作", x0, topBaseline(p, 908f), p);

        setText(p, 12f, Layout.MUTED, false, false, Paint.Align.LEFT);
        canvas.drawText("声音：" + (v.sound.isMuted() ? "关" : "开"), x0, topBaseline(p, 932f), p);
    }

    public static void drawOverlays(Canvas canvas, Paint p, GameView v) {
        if (v.confirmAction != null) {
            drawConfirm(canvas, p, v);
        } else if (v.paused || v.game.gameOver) {
            drawPauseOverlay(canvas, p, v);
        }
        if (v.noticeUntil > SystemClock.uptimeMillis() && v.noticeText != null && !v.noticeText.isEmpty()) {
            drawNotice(canvas, p, v);
        }
    }

    private static void drawPauseOverlay(Canvas canvas, Paint p, GameView v) {
        float cx = Layout.PAD + Layout.BOARD_W / 2f;
        float cy = Layout.PAD + Layout.BOARD_H / 2f;

        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.BG);
        canvas.drawRect(Layout.PAD, cy - 50f, Layout.PAD + Layout.BOARD_W, cy + 50f, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.BORDER);
        canvas.drawRect(Layout.PAD, cy - 50f, Layout.PAD + Layout.BOARD_W, cy + 50f, p);

        setText(p, 29f, v.game.gameOver ? Layout.RED : Layout.ACCENT, true, false, Paint.Align.CENTER);
        canvas.drawText(v.game.gameOver ? "游戏结束" : "已暂停", cx, centerBaseline(p, cy - 18f), p);

        setText(p, 13.3f, Layout.TEXT, false, false, Paint.Align.CENTER);
        if (v.game.gameOver) {
            canvas.drawText("得分 " + v.game.score + " · 最高 " + v.highScore, cx, centerBaseline(p, cy + 14f), p);
            canvas.drawText("点「重开」再来一局", cx, centerBaseline(p, cy + 34f), p);
        } else {
            canvas.drawText("点「暂停」继续", cx, centerBaseline(p, cy + 14f), p);
        }
    }

    private static void drawConfirm(Canvas canvas, Paint p, GameView v) {
        float x0 = 36f, y0 = 268f, x1 = 336f, y1 = 444f, cx = 186f;
        boolean exit = "exit".equals(v.confirmAction);

        p.setStyle(Paint.Style.FILL);
        p.setColor(0x99000000);
        canvas.drawRect(Layout.PAD, Layout.PAD, Layout.PAD + Layout.BOARD_W, Layout.PAD + Layout.BOARD_H, p);

        p.setColor(Layout.BORDER);
        canvas.drawRect(x0 - 2f, y0 - 2f, x1 + 2f, y1 + 2f, p);

        p.setColor(Layout.BOX_BG);
        canvas.drawRect(x0, y0, x1, y1, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(Layout.ACCENT);
        canvas.drawRect(x0, y0, x1, y1, p);

        setText(p, 18.5f, Layout.TEXT, true, false, Paint.Align.CENTER);
        canvas.drawText(exit ? "退出游戏？" : "清除最高分？", cx, centerBaseline(p, y0 + 30f), p);

        setText(p, 12f, Layout.MUTED, false, false, Paint.Align.CENTER);
        canvas.drawText(exit ? "确定要退出俄罗斯方块吗？" : ("当前最高分 " + v.highScore + "，确定清零吗？"), cx, centerBaseline(p, y0 + 68f), p);

        setText(p, 10.5f, Layout.DIM, false, false, Paint.Align.CENTER);
        canvas.drawText("点按下方按钮确认或取消", cx, centerBaseline(p, y0 + 108f), p);

        p.setStyle(Paint.Style.FILL);
        p.setColor(exit ? Layout.DANGER : Layout.WARN);
        canvas.drawRect(Layout.DIALOG_YES[0], Layout.DIALOG_YES[1], Layout.DIALOG_YES[2], Layout.DIALOG_YES[3], p);
        setText(p, 12f, Color.WHITE, true, false, Paint.Align.CENTER);
        canvas.drawText(exit ? "确定退出" : "确定清除", (Layout.DIALOG_YES[0] + Layout.DIALOG_YES[2]) / 2f, centerBaseline(p, (Layout.DIALOG_YES[1] + Layout.DIALOG_YES[3]) / 2f), p);

        p.setColor(Layout.BORDER);
        canvas.drawRect(Layout.DIALOG_NO[0], Layout.DIALOG_NO[1], Layout.DIALOG_NO[2], Layout.DIALOG_NO[3], p);
        setText(p, 12f, Layout.TEXT, true, false, Paint.Align.CENTER);
        canvas.drawText("取消", (Layout.DIALOG_NO[0] + Layout.DIALOG_NO[2]) / 2f, centerBaseline(p, (Layout.DIALOG_NO[1] + Layout.DIALOG_NO[3]) / 2f), p);
    }

    private static void drawNotice(Canvas canvas, Paint p, GameView v) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.BOX_BG);
        canvas.drawRect(62f, 26f, 310f, 58f, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.ACCENT);
        canvas.drawRect(62f, 26f, 310f, 58f, p);

        setText(p, 13f, Layout.TEXT, true, false, Paint.Align.CENTER);
        canvas.drawText(v.noticeText, 186f, centerBaseline(p, 42f), p);
    }

    private static void setText(Paint p, float size, int color, boolean bold, boolean mono, Paint.Align align) {
        p.setAntiAlias(true);
        p.setTypeface(Typeface.create(mono ? "monospace" : "sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        p.setTextSize(size);
        p.setColor(color);
        p.setTextAlign(align);
        p.setStyle(Paint.Style.FILL);
    }

    private static float topBaseline(Paint p, float topY) {
        return topY - p.getFontMetrics().top;
    }

    private static float centerBaseline(Paint p, float cy) {
        return cy - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
    }
}
