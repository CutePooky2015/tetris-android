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

    /** 首次启动的隐私政策同意弹窗（覆盖整页，显示在启动页之上）。 */
    public static void drawPrivacyDialog(Canvas canvas) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        // 全屏压暗
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xCC000000);
        canvas.drawRect(0f, 0f, Layout.W, Layout.H, p);

        float x0 = 36f, y0 = 170f, x1 = 540f, y1 = 664f;
        float cx = (x0 + x1) / 2f;

        p.setColor(Layout.BOX_BG);
        canvas.drawRect(x0, y0, x1, y1, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(Layout.ACCENT);
        canvas.drawRect(x0, y0, x1, y1, p);

        setText(p, 21f, Layout.TEXT, true, false, Paint.Align.CENTER);
        canvas.drawText("隐私政策提示", cx, centerBaseline(p, y0 + 44f), p);

        String[] lines = {
            "欢迎使用「方块消消乐」！我们非常重视你的隐私：",
            "· 不联网、不收集、不上传任何个人信息",
            "· 无广告、无第三方 SDK、无统计与推送",
            "· 仅申请「震动」权限用于游戏反馈",
            "· 最高分只保存在本机，卸载即清除"
        };
        setText(p, 13f, Layout.SUB, false, false, Paint.Align.LEFT);
        float ty = y0 + 96f;
        for (int i = 0; i < lines.length; i++) {
            canvas.drawText(lines[i], x0 + 30f, topBaseline(p, ty), p);
            ty += 28f;
        }

        // 可点击的《隐私政策》链接
        float linkCy = 478f;
        setText(p, 15f, Layout.ACCENT, true, false, Paint.Align.CENTER);
        canvas.drawText("查看《隐私政策》", cx, centerBaseline(p, linkCy), p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        canvas.drawLine(cx - 62f, linkCy + 12f, cx + 62f, linkCy + 12f, p);

        // 「同意并继续」主按钮
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.ACCENT);
        canvas.drawRect(Layout.PRIVACY_AGREE[0], Layout.PRIVACY_AGREE[1], Layout.PRIVACY_AGREE[2], Layout.PRIVACY_AGREE[3], p);
        setText(p, 15f, Layout.BG, true, false, Paint.Align.CENTER);
        canvas.drawText("同意并继续",
                (Layout.PRIVACY_AGREE[0] + Layout.PRIVACY_AGREE[2]) / 2f,
                centerBaseline(p, (Layout.PRIVACY_AGREE[1] + Layout.PRIVACY_AGREE[3]) / 2f), p);

        // 「不同意并退出」次按钮
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.BUTTON_BG);
        canvas.drawRect(Layout.PRIVACY_DISAGREE[0], Layout.PRIVACY_DISAGREE[1], Layout.PRIVACY_DISAGREE[2], Layout.PRIVACY_DISAGREE[3], p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setColor(Layout.BORDER);
        canvas.drawRect(Layout.PRIVACY_DISAGREE[0], Layout.PRIVACY_DISAGREE[1], Layout.PRIVACY_DISAGREE[2], Layout.PRIVACY_DISAGREE[3], p);
        setText(p, 15f, Layout.TEXT, true, false, Paint.Align.CENTER);
        canvas.drawText("不同意并退出",
                (Layout.PRIVACY_DISAGREE[0] + Layout.PRIVACY_DISAGREE[2]) / 2f,
                centerBaseline(p, (Layout.PRIVACY_DISAGREE[1] + Layout.PRIVACY_DISAGREE[3]) / 2f), p);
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
        canvas.drawText(exit ? "确定要退出游戏吗？" : ("当前最高分 " + v.highScore + "，确定清零吗？"), cx, centerBaseline(p, y0 + 68f), p);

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
