package io.github.villagersmustdie.pearlsignallab.signal;

import java.util.HashMap;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * 已加载区块内的信号机位置索引（仅服务端、仅服务器线程访问）。
 * <p>
 * 为什么要索引：回合结算只遍历「存在的机器」，而不是每 tick 扫描区块里所有方块实体。
 * 机器在 setLevel/onLoad 时登记、在 setRemoved/onChunkUnloaded 时注销；
 * 投递时如果发现邻居没登记（区块晚加载等边界情况），会就地补登记（自愈）。
 */
public final class MachineIndex {

    private static final Map<ResourceKey<Level>, LongOpenHashSet> INDEX = new HashMap<>();
    private static final long[] EMPTY = new long[0];

    private MachineIndex() {
    }

    public static void add(Level level, BlockPos pos) {
        if (level == null || level.isClientSide) {
            return;
        }
        INDEX.computeIfAbsent(level.dimension(), key -> new LongOpenHashSet(64)).add(pos.asLong());
    }

    public static void remove(Level level, BlockPos pos) {
        if (level == null || level.isClientSide) {
            return;
        }
        LongOpenHashSet set = INDEX.get(level.dimension());
        if (set != null) {
            set.remove(pos.asLong());
        }
    }

    public static long[] snapshot(Level level) {
        LongOpenHashSet set = INDEX.get(level.dimension());
        return set == null || set.isEmpty() ? EMPTY : set.toLongArray();
    }

    public static int size(Level level) {
        LongOpenHashSet set = INDEX.get(level.dimension());
        return set == null ? 0 : set.size();
    }

    public static void clearAll() {
        INDEX.clear();
    }
}
