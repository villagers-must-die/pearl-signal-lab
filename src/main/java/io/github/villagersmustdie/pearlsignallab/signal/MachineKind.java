package io.github.villagersmustdie.pearlsignallab.signal;

import io.github.villagersmustdie.pearlsignallab.PearlSignalLab;

/**
 * 规则 v4 的三种信号机（其中两种带变体，作者要求各自独立方块）。
 */
public enum MachineKind {

    /** 转发信号机：收到 n -> 每个可用端口各发 n */
    RELAY("singal_relay", 0, 0, true, false),
    /** 强化转发信号机：收到 n -> 每个可用端口各发 n+1 */
    RELAY_BOOST("singal_relay_enhanced", 1, 0, true, false),
    /** 挖掘信号机：收到 n -> 得分 ceil(log2 n)，不转发 */
    MINER("singal_miner", 0, 0, false, true),
    /** 发送信号机：1 张珍珠券 -> 1 个寿命 5 的信号（可经过 4 台机器） */
    EMITTER_SHORT("singal_generate", 0, 5, false, false),
    /** 延长发送信号机：1 张珍珠券 -> 1 个寿命 7 的信号（可经过 6 台机器） */
    EMITTER_LONG("singal_generate_extend", 0, 7, false, false);

    private final String id;
    private final int boost;
    private final int emitLife;
    private final boolean transmits;
    private final boolean miner;

    MachineKind(String id, int boost, int emitLife, boolean transmits, boolean miner) {
        this.id = id;
        this.boost = boost;
        this.emitLife = emitLife;
        this.transmits = transmits;
        this.miner = miner;
    }

    public String id() {
        return this.id;
    }

    /** 转发时给每个信号加的数量（0 = 原样转发）。 */
    public int boost() {
        return this.boost;
    }

    /** 发出信号的初始寿命（回合）；非发送机为 0。 */
    public int emitLife() {
        return this.emitLife;
    }

    public boolean transmits() {
        return this.transmits;
    }

    public boolean isMiner() {
        return this.miner;
    }

    public boolean isEmitter() {
        return this.emitLife > 0;
    }

    public String translationKey() {
        return "block." + PearlSignalLab.MODID + "." + this.id;
    }

    public String descriptionKey() {
        return translationKey() + ".desc";
    }
}
