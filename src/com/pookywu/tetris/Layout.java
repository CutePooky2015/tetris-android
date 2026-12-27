package com.pookywu.tetris;

public final class Layout {
    private Layout() {}

    public static final float W = 576f;
    public static final float H = 1024f;
    public static final float PAD = 16f;
    public static final float CELL = 34f;
    public static final float COLS = 10f;
    public static final float ROWS = 20f;
    public static final float BOARD_W = 340f;   // COLS * CELL
    public static final float BOARD_H = 680f;   // ROWS * CELL
    public static final float PANEL_X = 372f;
    public static final float PANEL_W = 188f;
    public static final float FOOTER_X = 16f;
    public static final float FOOTER_Y = 712f;
    public static final float FOOTER_W = 544f;
    public static final float FOOTER_H = 296f;

    // 颜色（ARGB）
    public static final int BG = 0xFF0b1220;
    public static final int PANEL_BG = 0xFF111c33;
    public static final int GRID = 0xFF1e293b;
    public static final int TEXT = 0xFFe2e8f0;
    public static final int MUTED = 0xFF8aa0c0;
    public static final int ACCENT = 0xFF38bdf8;
    public static final int BOX_BG = 0xFF0f172a;
    public static final int BORDER = 0xFF334155;
    public static final int SUB = 0xFFcbd5e1;      // 次要文字
    public static final int DIM = 0xFF64748b;      // 更暗文字
    public static final int COMMENT_OLD = 0xFF94a3b8;
    public static final int BUTTON_BG = 0xFF1c2b48;
    public static final int DANGER = 0xFFdc2626;
    public static final int WARN = 0xFFd97706;
    public static final int GREEN = 0xFF4ade80;
    public static final int RED = 0xFFf87171;

    // 底部触控按钮：{x0, y0, x1, y1}
    public static final int BTN_LEFT = 0;
    public static final int BTN_RIGHT = 1;
    public static final int BTN_ROTATE = 2;
    public static final int BTN_HOLD = 3;
    public static final int BTN_HARD = 4;
    public static final int BTN_AUTO = 5;
    public static final int BTN_PAUSE = 6;
    public static final int BTN_MUTE = 7;
    public static final int BTN_RESTART = 8;
    public static final int BTN_CLEAR_HIGH = 9;
    public static final float[][] BUTTONS = {
        {28f, 728f, 124f, 794f},
        {130f, 728f, 226f, 794f},
        {232f, 728f, 324f, 794f},
        {28f, 804f, 124f, 870f},
        {130f, 804f, 226f, 870f},
        {232f, 804f, 324f, 870f},
        {28f, 880f, 98f, 924f},
        {104f, 880f, 174f, 924f},
        {180f, 880f, 250f, 924f},
        {256f, 880f, 324f, 924f}
    };
    public static final String[] BUTTON_LABELS = {"←", "→", "旋转", "暂存", "硬降", "自动", "暂停", "静音", "重开", "清最高"};

    // 游戏内确认框（位于棋盘区域内）的按钮矩形 {x0, y0, x1, y1}
    public static final float[] DIALOG_YES = {48f, 396f, 162f, 432f};
    public static final float[] DIALOG_NO = {210f, 396f, 324f, 432f};

    // 启动页按钮矩形 {x0, y0, x1, y1}：两个按钮同尺寸 320x88
    public static final float[] START_BTN = {128f, 560f, 448f, 648f};
    public static final float[] QUIT_BTN = {128f, 676f, 448f, 764f};
    // 启动页底部「《隐私政策》」入口的可点击区域
    public static final float[] START_PRIVACY = {232f, 928f, 344f, 958f};

    // 首次启动隐私政策同意弹窗：可点击的《隐私政策》链接与两个按钮
    public static final float[] PRIVACY_LINK = {196f, 458f, 380f, 500f};
    public static final float[] PRIVACY_AGREE = {64f, 578f, 264f, 624f};
    public static final float[] PRIVACY_DISAGREE = {312f, 578f, 512f, 624f};

    // 点 (x, y) 是否在矩形 r 内
    public static boolean inRect(float x, float y, float[] r) {
        return x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3];
    }

    // 返回命中的按钮下标（0..9），没命中返回 -1
    public static int hitButton(float x, float y) {
        for (int i = 0; i < BUTTONS.length; i++) {
            if (inRect(x, y, BUTTONS[i])) {
                return i;
            }
        }
        return -1;
    }
}
