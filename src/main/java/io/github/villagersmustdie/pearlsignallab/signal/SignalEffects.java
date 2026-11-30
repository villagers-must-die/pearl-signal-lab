package io.github.villagersmustdie.pearlsignallab.signal;

import org.joml.Vector3f;

import io.github.villagersmustdie.pearlsignallab.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * 机器的视听反馈（规则 v4）。全部在服务端触发，由原版数据包广播给附近玩家。
 * <p>
 * 映射：
 * <ul>
 *   <li>转发/发送信号 → 经验球拾取音效</li>
 *   <li>挖掘得分 → 发射器发射音效 + dust color transition 粒子</li>
 *   <li>投券 → 附魔台使用音效</li>
 * </ul>
 * 注意：1.21.1 的 {@code SoundEvents} 里这几个字段是裸 {@code SoundEvent}，不要加 {@code .value()}。
 */
public final class SignalEffects {

    private static final RandomSource COSMETIC = RandomSource.create();

    private static final DustColorTransitionOptions PEARL_DUST = new DustColorTransitionOptions(
            new Vector3f(0.06F, 0.38F, 0.34F),
            new Vector3f(0.70F, 0.98F, 0.92F),
            1.1F);

    private SignalEffects() {
    }

    private static float volume() {
        return (float) (double) Config.SOUND_VOLUME.get();
    }

    private static boolean sounds() {
        return Config.SOUNDS.get() && volume() > 0.0F;
    }

    private static void play(ServerLevel level, BlockPos pos, SoundEvent event, float base, float pitch) {
        if (!sounds()) {
            return;
        }
        level.playSound(null, pos, event, SoundSource.BLOCKS, base * volume(), pitch);
    }

    /** 机器本回合发出了信号。每台每回合只响一次。 */
    public static void transmit(ServerLevel level, BlockPos pos) {
        if (!sounds()) {
            return;
        }
        level.playSound(null, pos, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS,
                0.35F * volume(), 1.55F + COSMETIC.nextFloat() * 0.35F);
    }

    /** 挖掘机得分：发射器音效 + 青色尘粒。 */
    public static void pearls(ServerLevel level, BlockPos pos, int count) {
        play(level, pos, SoundEvents.DISPENSER_LAUNCH, 0.55F, 1.0F);
        if (!Config.PARTICLES.get() || count <= 0) {
            return;
        }
        int particles = Math.min(6 + count * 3, 48);
        level.sendParticles(PEARL_DUST,
                pos.getX() + 0.5D, pos.getY() + 1.05D, pos.getZ() + 0.5D,
                particles, 0.32D, 0.22D, 0.32D, 0.0D);
    }

    /** 玩家把珍珠券塞进发送机。 */
    public static void ticketInserted(ServerLevel level, BlockPos pos) {
        play(level, pos, SoundEvents.ENCHANTMENT_TABLE_USE, 0.7F, 1.2F);
    }
}
