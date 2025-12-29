package com.example.demo.utils;

public class LevelUtils {
    // 定义等级对应的听歌量阶梯 (Lv.0 - Lv.10)
    private static final int[] LEVEL_THRESHOLDS = {
            0, 10, 100, 300, 800, 2000, 5000, 10000, 20000, 50000, 100000
    };

    // 等级对应的称号
    private static final String[] LEVEL_NAMES = {
            "音乐小白",    // Lv.0
            "乐坛新人",    // Lv.1
            "资深乐迷",    // Lv.2
            "音乐鉴赏家",  // Lv.3
            "耳朵怀孕了",  // Lv.4
            "黑胶发烧友",  // Lv.5
            "乐库活字典",  // Lv.6
            "节奏掌控者",  // Lv.7
            "灵魂乐评人",  // Lv.8
            "音乐先行者",  // Lv.9
            "乐神再世"     // Lv.10
    };

    /**
     * 根据听歌量计算当前等级
     */
    public static int calculateLevel(int listenCount) {
        for (int i = LEVEL_THRESHOLDS.length - 1; i >= 0; i--) {
            if (listenCount >= LEVEL_THRESHOLDS[i]) {
                return i;
            }
        }
        return 0;
    }
    // 🔥 新增：获取称号的方法
    public static String getLevelName(int level) {
        if (level < 0) return LEVEL_NAMES[0];
        if (level >= LEVEL_NAMES.length) return LEVEL_NAMES[LEVEL_NAMES.length - 1];
        return LEVEL_NAMES[level];
    }


    /**
     * 获取下一级所需的听歌总数
     */
    public static Integer getNextLevelThreshold(int currentLevel) {
        if (currentLevel >= LEVEL_THRESHOLDS.length - 1) return null; // 已达满级
        return LEVEL_THRESHOLDS[currentLevel + 1];
    }
}
