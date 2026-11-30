package io.github.villagersmustdie.pearlsignallab.signal;

import net.minecraft.core.Direction;

/**
 * 四个水平、以及方向掩码工具。
 * <p>
 * 索引 0=东 1=南 2=西 3=北，与方块状态属性、GUI 显示顺序严格一致。
 * 规则 v3 起不再有「均分」：一台机器每回合只把全部信号发给**随机一个**已连接的机器。
 */
public final class Dirs {

    public static final Direction[] ORDER = {
            Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH
    };

    private Dirs() {
    }

    public static int opposite(int index) {
        return (index + 2) & 3;
    }

    public static int indexOf(Direction direction) {
        for (int i = 0; i < ORDER.length; i++) {
            if (ORDER[i] == direction) {
                return i;
            }
        }
        return -1;
    }

    public static String name(int index) {
        return switch (index) {
            case 0 -> "east";
            case 1 -> "south";
            case 2 -> "west";
            default -> "north";
        };
    }

    public static int sum(int[] values) {
        int total = 0;
        for (int value : values) {
            total += value;
        }
        return total;
    }
}
