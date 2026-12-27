package com.pookywu.tetris;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

/** 启动页渲染：装饰方块、标题、最高分、开始游戏 / 退出游戏 两个按钮。 */
public final class StartRenderer {
    private StartRenderer() {}

    public static void draw(Canvas canvas, GameView v) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 1) 顶部装饰：一排 7 个彩色方块
        float x0 = 288f - (7 * 34f + 6 * 6f) / 2f;
        for (int i = 0; i < 7; i++) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(TetrisGame.COLORS[i]);
            canvas.drawRect(x0 + i * 40f, 170f, x0 + i * 40f + 34f, 170f + 34f, p);
            p.setColor(0x55FFFFFF);
            canvas.drawRect(x0 + i * 40f + 3f, 170f + 3f, x0 + i * 40f + 31f, 170f + 9f, p);
        }

        // 2) 大标题「方块消消乐」
        p.setTextSize(56f);
        p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        p.setColor(Layout.TEXT);
        p.setTextAlign(Paint.Align.CENTER);
        float baseline = 336f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
        canvas.drawText("方块消消乐", 288f, baseline, p);

        // 3) 副标题「安卓版 · 离线运行」
        p.setTextSize(14f);
        p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        p.setColor(Layout.ACCENT);
        baseline = 402f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
        canvas.drawText("安卓版 · 离线运行", 288f, baseline, p);

        // 4) 最高分（仅显示分数，不显示取得时间）
        if (v.highScore > 0) {
            p.setTextSize(18f);
            p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            p.setColor(Layout.SUB);
            baseline = 456f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
            canvas.drawText("最高分 " + v.highScore, 288f, baseline, p);
        } else {
            p.setTextSize(13f);
            p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            p.setColor(Layout.MUTED);
            baseline = 460f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
            canvas.drawText("还没有最高分，来创造第一条纪录吧", 288f, baseline, p);
        }

        // 5) 「开始游戏」主按钮
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.ACCENT);
        canvas.drawRect(Layout.START_BTN[0], Layout.START_BTN[1], Layout.START_BTN[2], Layout.START_BTN[3], p);
        p.setColor(Layout.BG);
        p.setTextSize(24f);
        p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        baseline = 604f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
        canvas.drawText("开始游戏", 288f, baseline, p);

        // 6) 「退出游戏」次按钮
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.BUTTON_BG);
        canvas.drawRect(Layout.QUIT_BTN[0], Layout.QUIT_BTN[1], Layout.QUIT_BTN[2], Layout.QUIT_BTN[3], p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setColor(Layout.BORDER);
        canvas.drawRect(Layout.QUIT_BTN[0], Layout.QUIT_BTN[1], Layout.QUIT_BTN[2], Layout.QUIT_BTN[3], p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.TEXT);
        p.setTextSize(24f);
        p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        baseline = 720f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
        canvas.drawText("退出游戏", 288f, baseline, p);

        // 7) 手势与按钮说明
        p.setColor(Layout.MUTED);
        p.setTextSize(12f);
        p.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        baseline = 860f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
        canvas.drawText("手势：左右滑移动 · 点按旋转 · 下滑硬降 · 长按暂存", 288f, baseline, p);
        p.setColor(Layout.DIM);
        p.setTextSize(11f);
        baseline = 886f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
        canvas.drawText("底部按钮：移动 / 旋转 / 暂存 / 硬降 / 自动 / 暂停 / 静音 / 重开 / 清最高", 288f, baseline, p);

        // 8) 隐私政策入口（可点击，打开在线隐私政策）
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.ACCENT);
        p.setTextSize(13f);
        p.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        baseline = 942f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
        canvas.drawText("《隐私政策》", 288f, baseline, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        canvas.drawLine(248f, 952f, 328f, 952f, p);
        p.setStyle(Paint.Style.FILL);

        // 9) 页脚版本
        p.setColor(Layout.DIM);
        p.setTextSize(10f);
        p.setTypeface(Typeface.create("monospace", Typeface.NORMAL));
        baseline = 968f - (p.getFontMetrics().ascent + p.getFontMetrics().descent) / 2f;
        canvas.drawText("v" + GameView.VERSION + " · 离线运行", 288f, baseline, p);
    }
}
