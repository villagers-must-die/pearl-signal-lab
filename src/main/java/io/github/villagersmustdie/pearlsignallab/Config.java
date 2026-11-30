package io.github.villagersmustdie.pearlsignallab;

import net.neoforged.neoforge.common.ModConfigSpec;

/** All tunable values (rules v4). Comments are ASCII so the generated TOML stays readable on every platform. */
public final class Config {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue ROUND_TICKS = BUILDER
            .comment("Round length in ticks. 40 ticks = 2 seconds; every machine settles on the same tick.")
            .defineInRange("roundTicks", 40, 5, 72000);

    public static final ModConfigSpec.IntValue MAX_SIGNAL = BUILDER
            .comment("Max signals a single machine may receive/send per round (clamped per lifetime bucket).")
            .defineInRange("maxSignal", 64, 1, 1_000_000);

    public static final ModConfigSpec.IntValue MAX_PEARLS = BUILDER
            .comment("Max ender pearls a single miner may produce per round.")
            .defineInRange("maxPearlsPerRound", 16, 0, 4096);

    public static final ModConfigSpec.IntValue MAX_TICKETS = BUILDER
            .comment("Max pearl papers buffered inside one emitter (cannot exceed the item stack size, 16).")
            .defineInRange("maxTickets", 16, 1, 16);

    public static final ModConfigSpec.BooleanValue PARTICLES = BUILDER
            .comment("Play particles when a miner scores.")
            .define("particles", true);

    public static final ModConfigSpec.BooleanValue SOUNDS = BUILDER
            .comment("Play machine sounds (relay, scoring, ticket insertion).")
            .define("sounds", true);

    public static final ModConfigSpec.DoubleValue SOUND_VOLUME = BUILDER
            .comment("Sound volume multiplier: 0 = silent, 1 = default, 2 = double.")
            .defineInRange("soundVolume", 1.0D, 0.0D, 2.0D);

    /**
     * Performance: switching between standby/light (and closed/open) changes a block state,
     * which queues light-engine work and makes clients rebuild chunk meshes. With no player
     * nearby that work is pure waste, so it is skipped by default.
     */
    public static final ModConfigSpec.BooleanValue FLASH_ONLY_NEAR_PLAYERS = BUILDER
            .comment("Only switch standby/light (and closed/open) when a player is within 64 blocks.",
                    "Disabling this makes distant machines keep updating chunks every round.")
            .define("flashOnlyNearPlayers", true);

    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
