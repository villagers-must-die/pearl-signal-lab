package io.github.villagersmustdie.pearlsignallab.registry;

import io.github.villagersmustdie.pearlsignallab.PearlSignalLab;
import io.github.villagersmustdie.pearlsignallab.blockentity.MachineBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, PearlSignalLab.MODID);

    /** 五种机器方块共用一个方块实体类型；管道没有实体。 */
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineBlockEntity>> MACHINE =
            BLOCK_ENTITIES.register("machine", () -> BlockEntityType.Builder.of(
                    MachineBlockEntity::new,
                    ModBlocks.SINGAL_RELAY.get(),
                    ModBlocks.SINGAL_RELAY_ENHANCED.get(),
                    ModBlocks.SINGAL_MINER.get(),
                    ModBlocks.SINGAL_GENERATE.get(),
                    ModBlocks.SINGAL_GENERATE_EXTEND.get()
            ).build(null));

    private ModBlockEntities() {
    }
}
