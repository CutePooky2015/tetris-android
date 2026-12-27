package com.pookywu.tetris;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.DashPathEffect;

public final class Renderer {
    private Renderer() {}

    public static void draw(Canvas canvas, GameView v) {
        TetrisGame g = v.game;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        // 棋盘底
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.BOX_BG);
        canvas.drawRect(Layout.PAD - 2, Layout.PAD - 2, Layout.PAD + Layout.BOARD_W + 2, Layout.PAD + Layout.BOARD_H + 2, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(Layout.BORDER);
        canvas.drawRect(Layout.PAD - 2, Layout.PAD - 2, Layout.PAD + Layout.BOARD_W + 2, Layout.PAD + Layout.BOARD_H + 2, p);

        // 网格
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.GRID);
        for (int i = 1; i < Layout.COLS; i++) {
            canvas.drawLine(Layout.PAD + i * Layout.CELL, Layout.PAD, Layout.PAD + i * Layout.CELL, Layout.PAD + Layout.BOARD_H, p);
        }
        for (int j = 1; j < Layout.ROWS; j++) {
            canvas.drawLine(Layout.PAD, Layout.PAD + j * Layout.CELL, Layout.PAD + Layout.BOARD_W, Layout.PAD + j * Layout.CELL, p);
        }

        // 已锁定方块
        for (int r = 0; r < Layout.ROWS; r++) {
            for (int c = 0; c < Layout.COLS; c++) {
                char ch = g.board[r][c];
                if (ch != ' ') {
                    block(canvas, p, Layout.PAD + c * Layout.CELL, Layout.PAD + r * Layout.CELL, TetrisGame.COLORS[TetrisGame.kindIndex(ch)], Layout.CELL);
                }
            }
        }

        // 硬降拖影
        for (GameView.Trail t : v.trailRects) {
            p.setStyle(Paint.Style.FILL);
            p.setColor(t.color);
            p.setAlpha(128);
            canvas.drawRect(t.x0, t.y0, t.x1, t.y1, p);
            p.setAlpha(255);
        }

        if (!g.gameOver) {
            // 幽灵落点
            int gy = g.ghostY();
            int[][] cells = TetrisGame.PIECES[TetrisGame.kindIndex(g.kind)][g.rot];
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.5f);
            p.setColor(0xFF64748b);
            p.setPathEffect(new DashPathEffect(new float[]{6f, 4f}, 0f));
            for (int[] cell : cells) {
                int gx = g.x + cell[0];
                int yy = gy + cell[1];
                if (0 <= yy && yy < Layout.ROWS) {
                    canvas.drawRect(Layout.PAD + gx * Layout.CELL + 2, Layout.PAD + yy * Layout.CELL + 2, Layout.PAD + gx * Layout.CELL + Layout.CELL - 2, Layout.PAD + yy * Layout.CELL + Layout.CELL - 2, p);
                }
            }
            p.setPathEffect(null);

            // 当前方块
            for (int[] cell : cells) {
                int px = g.x + cell[0];
                int py = g.y + cell[1];
                if (0 <= py && py < Layout.ROWS) {
                    block(canvas, p, Layout.PAD + px * Layout.CELL, Layout.PAD + py * Layout.CELL, TetrisGame.COLORS[TetrisGame.kindIndex(g.kind)], Layout.CELL);
                }
            }
        }

        // 消行闪烁
        for (int r : v.flashRows) {
            if (0 <= r && r < Layout.ROWS) {
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.WHITE);
                p.setAlpha(140);
                canvas.drawRect(Layout.PAD + 1, Layout.PAD + r * Layout.CELL + 1, Layout.PAD + Layout.BOARD_W - 1, Layout.PAD + (r + 1) * Layout.CELL - 1, p);
                p.setAlpha(255);
            }
        }

        // 右上信息面板
        drawPanel(canvas, p, v);

        // 底部卡片
        drawFooter(canvas, p, v);

        // 覆盖层（确认框 / 暂停面板 / 顶部提示）
        OverlayRenderer.drawOverlays(canvas, p, v);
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

    private static void block(Canvas c, Paint p, float x0, float y0, int color, float size) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(color);
        c.drawRect(x0 + 1, y0 + 1, x0 + size - 1, y0 + size - 1, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.BG);
        c.drawRect(x0 + 1, y0 + 1, x0 + size - 1, y0 + size - 1, p);
        float light = Math.max(2f, size * 0.2f);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0x55FFFFFF);
        c.drawRect(x0 + 3, y0 + 3, x0 + size - 3, y0 + 3 + light, p);
    }

    private static void pieceBox(Canvas c, Paint p, float x, float y, float w, float h, char kind, float cell, String placeholder) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.BOX_BG);
        c.drawRect(x, y, x + w, y + h, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.BORDER);
        c.drawRect(x, y, x + w, y + h, p);
        if (kind == 0 || kind == '_') {
            if (placeholder != null && !placeholder.isEmpty()) {
                setText(p, 10.5f, 0xFF475569, false, false, Paint.Align.CENTER);
                c.drawText(placeholder, x + w / 2, centerBaseline(p, y + h / 2), p);
            }
            return;
        }
        int[][] cells = TetrisGame.PIECES[TetrisGame.kindIndex(kind)][0];
        int minC = Integer.MAX_VALUE, maxC = Integer.MIN_VALUE, minR = Integer.MAX_VALUE, maxR = Integer.MIN_VALUE;
        for (int[] cc : cells) {
            minC = Math.min(minC, cc[0]);
            maxC = Math.max(maxC, cc[0]);
            minR = Math.min(minR, cc[1]);
            maxR = Math.max(maxR, cc[1]);
        }
        float bw = (maxC - minC + 1) * cell;
        float bh = (maxR - minR + 1) * cell;
        float ox = x + (w - bw) / 2f - minC * cell;
        float oy = y + (h - bh) / 2f - minR * cell;
        for (int[] c0 : cells) {
            block(c, p, ox + c0[0] * cell, oy + c0[1] * cell, TetrisGame.COLORS[TetrisGame.kindIndex(kind)], cell);
        }
    }

    private static void drawPanel(Canvas canvas, Paint p, GameView v) {
        TetrisGame g = v.game;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.PANEL_BG);
        canvas.drawRect(Layout.PANEL_X, Layout.PAD, Layout.PANEL_X + Layout.PANEL_W, Layout.PAD + Layout.BOARD_H, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.BORDER);
        canvas.drawRect(Layout.PANEL_X, Layout.PAD, Layout.PANEL_X + Layout.PANEL_W, Layout.PAD + Layout.BOARD_H, p);

        float lx = Layout.PANEL_X + 14f;
        float rx = Layout.PANEL_X + Layout.PANEL_W - 14f;
        float cx = Layout.PANEL_X + Layout.PANEL_W / 2f;

        setText(p, 24f, Layout.TEXT, true, false, Paint.Align.LEFT);
        canvas.drawText("方块消消乐", lx, topBaseline(p, 36f), p);

        setText(p, 12f, Layout.ACCENT, false, false, Paint.Align.LEFT);
        canvas.drawText("安卓版 · 离线运行", lx, topBaseline(p, 74f), p);

        setText(p, 21f, Layout.SUB, true, false, Paint.Align.LEFT);
        canvas.drawText("得分", lx, topBaseline(p, 120f), p);
        setText(p, 27f, Layout.TEXT, true, true, Paint.Align.RIGHT);
        canvas.drawText(String.valueOf(g.score), rx, topBaseline(p, 116f), p);

        setText(p, 15f, Layout.MUTED, true, false, Paint.Align.LEFT);
        canvas.drawText("最高", lx, topBaseline(p, 162f), p);
        setText(p, 17f, Layout.SUB, true, true, Paint.Align.RIGHT);
        canvas.drawText(String.valueOf(Math.max(v.highScore, g.score)), rx, topBaseline(p, 162f), p);

        if (v.highScore > 0 && v.highAt != null && !v.highAt.isEmpty()) {
            setText(p, 10.5f, Layout.DIM, false, true, Paint.Align.RIGHT);
            canvas.drawText(v.highAt, rx, topBaseline(p, 186f), p);
        }

        setText(p, 10.5f, Layout.MUTED, false, false, Paint.Align.LEFT);
        canvas.drawText("消行 / 等级 / 连击", lx, topBaseline(p, 216f), p);

        String comboText = g.combo > 0 ? "x" + (g.combo + 1) : "-";
        setText(p, 14f, Layout.TEXT, true, true, Paint.Align.LEFT);
        canvas.drawText(g.lines + "  Lv." + g.level + "  连击 " + comboText, lx, topBaseline(p, 234f), p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.GRID);
        canvas.drawLine(lx, 272f, rx, 272f, p);

        setText(p, 10.5f, Layout.MUTED, false, false, Paint.Align.CENTER);
        canvas.drawText("暂存", cx, centerBaseline(p, 290f), p);
        pieceBox(canvas, p, Layout.PANEL_X + 40f, 310f, 108f, 68f, g.holdKind, 16f, "空");

        setText(p, 10.5f, Layout.MUTED, false, false, Paint.Align.CENTER);
        canvas.drawText("下一个", cx, centerBaseline(p, 402f), p);
        for (int i = 0; i < 3; i++) {
            char k = (g.nextQueue != null && i < g.nextQueue.length) ? g.nextQueue[i] : 0;
            if (k == '_') k = 0;
            pieceBox(canvas, p, Layout.PANEL_X + 40f, 422f + i * 80f, 108f, 68f, k, 16f, "");
        }
    }

    private static void drawFooter(Canvas canvas, Paint p, GameView v) {
        TetrisGame g = v.game;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Layout.PANEL_BG);
        canvas.drawRect(Layout.FOOTER_X, Layout.FOOTER_Y, Layout.FOOTER_X + Layout.FOOTER_W, Layout.FOOTER_Y + Layout.FOOTER_H, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.BORDER);
        canvas.drawRect(Layout.FOOTER_X, Layout.FOOTER_Y, Layout.FOOTER_X + Layout.FOOTER_W, Layout.FOOTER_Y + Layout.FOOTER_H, p);

        for (int i = 0; i < 10; i++) {
            float[] r = Layout.BUTTONS[i];
            RectF rf = new RectF(r[0], r[1], r[2], r[3]);
            boolean active = false;
            int fill = Layout.BUTTON_BG;
            int stroke = Layout.BORDER;
            int textColor = Layout.TEXT;
            if (i == Layout.BTN_AUTO && v.autoPlay) {
                active = true;
                fill = 0xFF14532d;
                stroke = Layout.GREEN;
                textColor = 0xFFbbf7d0;
            } else if (i == Layout.BTN_PAUSE && v.paused) {
                active = true;
                fill = 0xFF0c4a6e;
                stroke = Layout.ACCENT;
                textColor = Layout.TEXT;
            } else if (i == Layout.BTN_MUTE && v.sound.isMuted()) {
                active = true;
                fill = 0xFF7c2d12;
                stroke = 0xFFfb923c;
                textColor = 0xFFfed7aa;
            }
            p.setStyle(Paint.Style.FILL);
            p.setColor(fill);
            canvas.drawRoundRect(rf, 10f, 10f, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(active ? 2f : 1f);
            p.setColor(stroke);
            canvas.drawRoundRect(rf, 10f, 10f, p);

            String label = Layout.BUTTON_LABELS[i];
            if (i == Layout.BTN_PAUSE) {
                label = v.paused ? "继续" : "暂停";
            } else if (i == Layout.BTN_MUTE) {
                label = v.sound.isMuted() ? "已静音" : "静音";
            }
            float textSize = 17f;
            if (i == Layout.BTN_LEFT || i == Layout.BTN_RIGHT) {
                textSize = 24f;
            } else if (i >= Layout.BTN_PAUSE) {
                textSize = 12f;
            }
            setText(p, textSize, textColor, true, false, Paint.Align.CENTER);
            canvas.drawText(label, (r[0] + r[2]) / 2f, centerBaseline(p, (r[1] + r[3]) / 2f), p);
        }

        // 中间竖分隔线
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        p.setColor(Layout.GRID);
        canvas.drawLine(336f, 728f, 336f, 992f, p);

        // 左下：手势提示
        setText(p, 10.5f, Layout.MUTED, false, false, Paint.Align.LEFT);
        canvas.drawText("棋盘手势：左右滑移动 · 点按旋转", 28f, topBaseline(p, 938f), p);
        canvas.drawText("下滑硬降 · 长按暂存", 28f, topBaseline(p, 956f), p);
        setText(p, 10.5f, Layout.DIM, false, false, Paint.Align.LEFT);
        canvas.drawText("返回键：退出确认", 28f, topBaseline(p, 978f), p);

        // 右下：游戏点评 / 本局数据 / 模式 / 声音
        OverlayRenderer.drawFooterRight(canvas, p, v);
    }
}
