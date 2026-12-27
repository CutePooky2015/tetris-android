package com.pookywu.tetris;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class Quips {
    private Random rng;
    private String lastQuip;

    private static final Map<Integer, List<String>> CLEAR_QUIPS = new HashMap<>();
    private static final List<String> COMBO_QUIPS = new ArrayList<>();
    private static final Map<Integer, List<String>> OVER_QUIPS = new HashMap<>();

    static {
        CLEAR_QUIPS.put(1, Arrays.asList("单行消除，稳扎稳打！", "稳稳的一行，节奏不错！", "小步快跑，先消一行！", "一行的快乐，也很实在。"));
        CLEAR_QUIPS.put(2, Arrays.asList("双行消除，手感在线！", "一箭双雕，漂亮！", "两行一起消，效率翻倍！", "双连消，节奏起来了！"));
        CLEAR_QUIPS.put(3, Arrays.asList("三行消除，全场瞩目！", "三行连消，行云流水！", "一次三行，太顶了！"));
        CLEAR_QUIPS.put(4, Arrays.asList("四连消！直接封神！", "TETRIS！满屏震撼！", "四行全清，全场起立！"));

        COMBO_QUIPS.add("连击 x{n}，根本停不下来！");
        COMBO_QUIPS.add("连续消行 x{n}，太丝滑了！");
        COMBO_QUIPS.add("{n} 连击！手感和运气都在！");
        COMBO_QUIPS.add("连击 x{n}，稳住别浪！");

        OVER_QUIPS.put(5000, Arrays.asList("5000+ 高分收场，太强了！", "这分数，值得炫耀一下！"));
        OVER_QUIPS.put(1500, Arrays.asList("分数不错，下次冲更高！", "稳稳上分，表现很棒！"));
        OVER_QUIPS.put(300, Arrays.asList("稳中有进，继续加油！", "手感渐佳，再来一局！"));
        OVER_QUIPS.put(0, Arrays.asList("新手上路，再来一局！", "别灰心，下一局更精彩！"));
    }

    public Quips() {
        this(new Random());
    }

    public Quips(Random rng) {
        this.rng = rng;
    }

    private String pick(List<String> pool) {
        List<String> choices = new ArrayList<>(pool);
        if (choices.size() > 1 && lastQuip != null && choices.contains(lastQuip)) {
            choices.remove(lastQuip);
        }
        lastQuip = choices.get(rng.nextInt(choices.size()));
        return lastQuip;
    }

    public String lineQuip(int cleared, int combo) {
        if (combo > 0) {
            List<String> comboChoices = new ArrayList<>();
            for (String template : COMBO_QUIPS) {
                comboChoices.add(template.replace("{n}", String.valueOf(combo + 1)));
            }
            return pick(comboChoices);
        } else {
            int key = Math.min(Math.max(cleared, 1), 4);
            return pick(CLEAR_QUIPS.get(key));
        }
    }

    public String gameOverQuip(int score) {
        if (score >= 5000) {
            return pick(OVER_QUIPS.get(5000));
        } else if (score >= 1500) {
            return pick(OVER_QUIPS.get(1500));
        } else if (score >= 300) {
            return pick(OVER_QUIPS.get(300));
        } else {
            return pick(OVER_QUIPS.get(0));
        }
    }
}
