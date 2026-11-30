package io.github.villagersmustdie.pearlsignallab.block.pipe;

import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 管道的碰撞箱：与模型 JSON 里的元素完全一致，按方块的 90° 旋转换算到方块空间。
 * <p>
 * 模型（作者提供）：
 * <ul>
 *   <li>直管：(5,3,0) → (11,10,16)，沿 Z 轴；</li>
 *   <li>弯管：北臂 (5,3,0)→(11,10,11) 与东臂 (11,3,5)→(16,10,11)。</li>
 * </ul>
 * 旋转规则与方块状态一致：y=90 把 (x,z) 映射到 (16-z, x)，即在俯视视角下顺时针转 90°。
 */
public final class PipeShapes {

    /** 直管：沿 Z（axis=z）。 */
    public static final VoxelShape STRAIGHT_Z = box(5, 3, 0, 11, 10, 16, 0);
    /** 直管：沿 X（axis=x）。 */
    public static final VoxelShape STRAIGHT_X = box(5, 3, 0, 11, 10, 16, 1);

    /** 弯管：索引 = {@link PipeCorner#ordinal()}，与 blockstate 的 y 旋转一一对应。 */
    public static final VoxelShape[] CORNER = new VoxelShape[4];

    static {
        for (int quarter = 0; quarter < 4; quarter++) {
            CORNER[quarter] = Shapes.or(
                    box(5, 3, 0, 11, 10, 11, quarter),
                    box(11, 3, 5, 16, 10, 11, quarter));
        }
    }

    private PipeShapes() {
    }

    /** 把模型坐标（0~16）里的一根盒子按 quarter 个 90° 旋转后转成方块空间的形状。 */
    private static VoxelShape box(double x1, double y1, double z1, double x2, double y2, double z2, int quarter) {
        double[] a = turn(x1, z1, quarter);
        double[] b = turn(x2, z2, quarter);
        return Shapes.box(
                Math.min(a[0], b[0]) / 16.0, y1 / 16.0, Math.min(a[1], b[1]) / 16.0,
                Math.max(a[0], b[0]) / 16.0, y2 / 16.0, Math.max(a[1], b[1]) / 16.0);
    }

    private static double[] turn(double x, double z, int quarter) {
        return switch (quarter & 3) {
            case 1 -> new double[]{16 - z, x};
            case 2 -> new double[]{16 - x, 16 - z};
            case 3 -> new double[]{z, 16 - x};
            default -> new double[]{x, z};
        };
    }
}
