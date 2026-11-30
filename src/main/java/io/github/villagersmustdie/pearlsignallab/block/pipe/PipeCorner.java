package io.github.villagersmustdie.pearlsignallab.block.pipe;

import io.github.villagersmustdie.pearlsignallab.signal.Dirs;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/**
 * L 管的四种拐角：两个相邻方向。
 * 下标/顺序与方块状态的道具值一致，模型按 {@link #rotation()} 旋转。
 */
public enum PipeCorner implements StringRepresentable {

    NORTH_EAST("north_east", Direction.NORTH, Direction.EAST, 0),
    EAST_SOUTH("east_south", Direction.EAST, Direction.SOUTH, 90),
    SOUTH_WEST("south_west", Direction.SOUTH, Direction.WEST, 180),
    WEST_NORTH("west_north", Direction.WEST, Direction.NORTH, 270);

    private final String id;
    private final Direction first;
    private final Direction second;
    private final int rotation;

    PipeCorner(String id, Direction first, Direction second, int rotation) {
        this.id = id;
        this.first = first;
        this.second = second;
        this.rotation = rotation;
    }

    @Override
    public String getSerializedName() {
        return this.id;
    }

    public Direction first() {
        return this.first;
    }

    public Direction second() {
        return this.second;
    }

    public int rotation() {
        return this.rotation;
    }

    /** 该方向是否是本管的开口。 */
    public boolean has(Direction direction) {
        return direction == this.first || direction == this.second;
    }

    /** 给定一个出口方向，返回本管的另一端；不是本管的端口则返回 null。 */
    public Direction other(Direction incoming) {
        if (incoming == this.first) {
            return this.second;
        }
        if (incoming == this.second) {
            return this.first;
        }
        return null;
    }

    /** 由玩家朝向推出拐角（取水平方向）。 */
    public static PipeCorner fromDirections(Direction a, Direction b) {
        for (PipeCorner corner : values()) {
            if ((corner.first == a && corner.second == b) || (corner.first == b && corner.second == a)) {
                return corner;
            }
        }
        return NORTH_EAST;
    }

    /** 与 model 的 UV/朝向无关的调试用名字。 */
    public String debug() {
        return Dirs.name(Dirs.indexOf(this.first)) + "+" + Dirs.name(Dirs.indexOf(this.second));
    }
}
