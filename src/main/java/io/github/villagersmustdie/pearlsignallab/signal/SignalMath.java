package io.github.villagersmustdie.pearlsignallab.signal;

/**
 * 规则 v4 的纯数学部分（没有随机，全部确定）。
 */
public final class SignalMath {

    /** 信号寿命上限（最长变体 = 7 回合）。数组下标 = 剩余寿命。 */
    public static final int MAX_LIFE = 7;

    private SignalMath() {
    }

    /**
     * 挖掘得分：ceil(log2(n))。
     * <pre>
     *   n:  1  2  3  4  5  6  7  8  9
     * 分:  0  1  2  2  3  3  3  3  4
     * </pre>
     */
    public static int score(int n) {
        if (n <= 1) {
            return 0;
        }
        int score = 0;
        int value = 1;
        while (value < n) {
            value <<= 1;
            score++;
        }
        return score;
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
