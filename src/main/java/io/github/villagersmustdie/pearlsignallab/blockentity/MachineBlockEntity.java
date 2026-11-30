package io.github.villagersmustdie.pearlsignallab.blockentity;

import java.util.Arrays;
import java.util.List;

import io.github.villagersmustdie.pearlsignallab.Config;
import io.github.villagersmustdie.pearlsignallab.block.MachineBlock;
import io.github.villagersmustdie.pearlsignallab.registry.ModBlockEntities;
import io.github.villagersmustdie.pearlsignallab.registry.ModItems;
import io.github.villagersmustdie.pearlsignallab.signal.MachineKind;
import io.github.villagersmustdie.pearlsignallab.signal.MachineIndex;
import io.github.villagersmustdie.pearlsignallab.signal.MachinePorts;
import io.github.villagersmustdie.pearlsignallab.signal.SignalEffects;
import io.github.villagersmustdie.pearlsignallab.signal.SignalMath;
import io.github.villagersmustdie.pearlsignallab.signal.SignalRounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * 规则 v4 的信号机方块实体。
 * <p>
 * 核心模型：
 * <ul>
 *   <li>信号带**寿命**，按剩余寿命分桶存放（{@code inbox[life]}）。转发时寿命 -1，减到 0 即消失。</li>
 *   <li>转发向**所有**可用端口各发一份完整拷贝（不排除来源，允许回环）。</li>
 *   <li>管道只是「加长的一段导线」，传输在投递阶段瞬时完成。</li>
 *   <li>挖掘机收到 n 得 {@code ceil(log2 n)} 分，不转发。</li>
 * </ul>
 */
public class MachineBlockEntity extends BlockEntity {

    private final MachineKind kind;
    /** 收件箱：下标 = 剩余寿命（1..MAX_LIFE） */
    private final int[] inbox = new int[SignalMath.MAX_LIFE + 1];
    /** 发件箱：下标 = 发送时的寿命 */
    private final int[] outbox = new int[SignalMath.MAX_LIFE + 1];
    private int pendingPearls;
    private int tickets;
    private long lastRound = Long.MIN_VALUE;
    private int lastIn;
    private int lastOut;

    private final IItemHandler ticketHandler = new TicketHandler();

    public MachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MACHINE.get(), pos, state);
        this.kind = state.getBlock() instanceof MachineBlock machine ? machine.getKind() : MachineKind.RELAY;
    }

    // ---------------------------------------------------------------- 索引

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        MachineIndex.add(level, this.worldPosition);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        if (this.level != null) {
            MachineIndex.add(this.level, this.worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        if (this.level != null) {
            MachineIndex.remove(this.level, this.worldPosition);
        }
        super.setRemoved();
    }

    // ---------------------------------------------------------------- 回合：计算

    public void computeRound(ServerLevel level, long round) {
        if (this.lastRound == round) {
            return;
        }
        this.lastRound = round;
        Arrays.fill(this.outbox, 0);
        this.lastOut = 0;

        int incoming = 0;
        for (int life = 1; life <= SignalMath.MAX_LIFE; life++) {
            incoming += this.inbox[life];
        }
        this.lastIn = incoming;
        if (incoming <= 0 && !this.kind.isEmitter()) {
            Arrays.fill(this.inbox, 0);
            return;
        }

        if (this.kind.isMiner()) {
            int score = 0;
            for (int life = 1; life <= SignalMath.MAX_LIFE; life++) {
                if (this.inbox[life] > 0) {
                    score += SignalMath.score(this.inbox[life]);
                }
            }
            int cap = Math.max(0, Config.MAX_PEARLS.get());
            this.pendingPearls += Math.min(score, cap);
        } else if (this.kind.isEmitter()) {
            if (this.tickets > 0 && MachinePorts.mask(level, this.worldPosition) != 0) {
                this.tickets--;
                int life = Math.min(this.kind.emitLife(), SignalMath.MAX_LIFE);
                this.outbox[life] = 1;
                this.lastOut = 1;
                setChanged();
            }
        } else {
            int cap = Math.max(1, Config.MAX_SIGNAL.get());
            for (int life = 1; life <= SignalMath.MAX_LIFE; life++) {
                int count = this.inbox[life];
                if (count > 0) {
                    this.outbox[life] = Math.min(count + this.kind.boost(), cap);
                    this.lastOut += this.outbox[life];
                }
            }
        }

        Arrays.fill(this.inbox, 0);
    }

    // ---------------------------------------------------------------- 回合：投递

    public void deliverRound(ServerLevel level) {
        boolean transmitted = false;
        List<BlockPos> targets = null;
        int cap = Math.max(1, Config.MAX_SIGNAL.get());

        for (int life = 1; life <= SignalMath.MAX_LIFE; life++) {
            int count = this.outbox[life];
            if (count <= 0) {
                continue;
            }
            int nextLife = life - 1;
            if (nextLife < 1) {
                SignalRounds.addLost(count);      // 寿命耗尽，就地消失
                continue;
            }
            if (targets == null) {
                targets = MachinePorts.deliveryTargets(level, this.worldPosition);
            }
            for (BlockPos target : targets) {
                if (level.getBlockEntity(target) instanceof MachineBlockEntity other) {
                    int[] dest = other.inbox;
                    dest[nextLife] = (int) Math.min((long) dest[nextLife] + count, cap);
                    MachineIndex.add(level, target);
                    transmitted = true;
                }
            }
        }
        if (transmitted) {
            SignalEffects.transmit(level, this.worldPosition);
            // 转发 / 增幅转发：发送后切到闪光贴图并点亮 10 tick（规则 v4.2）
            if ((this.kind == MachineKind.RELAY || this.kind == MachineKind.RELAY_BOOST)
                    && level.getBlockState(this.worldPosition).getBlock() instanceof MachineBlock block) {
                block.flash(level, this.worldPosition);
            }
        }
        if (this.pendingPearls > 0) {
            payout(level, this.pendingPearls);
            // 挖掘机产珠：切到开启贴图 20 tick（规则 v4.2）
            if (level.getBlockState(this.worldPosition).getBlock() instanceof MachineBlock block) {
                block.flashOpen(level, this.worldPosition);
            }
            this.pendingPearls = 0;
        }
    }

    /** 珍珠：上方是容器就塞容器，否则生成在正上方。 */
    private void payout(ServerLevel level, int count) {
        if (count <= 0) {
            return;
        }
        SignalEffects.pearls(level, this.worldPosition, count);
        IItemHandler above = level.getCapability(Capabilities.ItemHandler.BLOCK, this.worldPosition.above(), null);
        if (above == null) {
            spawnAbove(level, new ItemStack(net.minecraft.world.item.Items.ENDER_PEARL, count));
            return;
        }
        for (int i = 0; i < count; i++) {
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(
                    above, new ItemStack(net.minecraft.world.item.Items.ENDER_PEARL), false);
            if (!remainder.isEmpty()) {
                spawnAbove(level, remainder);
            }
        }
    }

    private void spawnAbove(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        ItemEntity entity = new ItemEntity(level,
                this.worldPosition.getX() + 0.5D,
                this.worldPosition.getY() + 1.05D,
                this.worldPosition.getZ() + 0.5D,
                stack);
        entity.setDefaultPickUpDelay();
        level.addFreshEntity(entity);
    }

    // ---------------------------------------------------------------- 数据访问

    public MachineKind getKind() {
        return this.kind;
    }

    public int getLastIn() {
        return this.lastIn;
    }

    public int getLastOut() {
        return this.lastOut;
    }

    public int getTickets() {
        return this.tickets;
    }

    public int getMaxTickets() {
        return Math.min(Math.max(1, Config.MAX_TICKETS.get()),
                ModItems.PEARL_PAPER.get().getDefaultInstance().getMaxStackSize());
    }

    public int insertTickets(int amount) {
        int space = getMaxTickets() - this.tickets;
        int accepted = Math.min(amount, Math.max(0, space));
        if (accepted > 0) {
            this.tickets += accepted;
            setChanged();
        }
        return accepted;
    }

    public IItemHandler getTicketHandler() {
        return this.ticketHandler;
    }

    public Component getDisplayName() {
        return Component.translatable(this.kind.translationKey());
    }

    // ---------------------------------------------------------------- 持久化

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray("Inbox", this.inbox.clone());
        tag.putInt("Tickets", this.tickets);
        tag.putInt("PendingPearls", this.pendingPearls);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Arrays.fill(this.inbox, 0);
        int[] stored = tag.getIntArray("Inbox");
        for (int i = 0; i < Math.min(this.inbox.length, stored.length); i++) {
            this.inbox[i] = Math.max(0, stored[i]);
        }
        this.tickets = tag.getInt("Tickets");
        this.pendingPearls = tag.getInt("PendingPearls");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt("Tickets", this.tickets);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // ---------------------------------------------------------------- 券槽

    private final class TicketHandler implements IItemHandler {

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            int shown = Math.min(tickets, getMaxTickets());
            return shown <= 0 ? ItemStack.EMPTY : new ItemStack(ModItems.PEARL_PAPER.get(), shown);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !stack.is(ModItems.PEARL_PAPER.get())) {
                return stack;
            }
            int accepted = simulate
                    ? Math.min(stack.getCount(), Math.max(0, getMaxTickets() - tickets))
                    : insertTickets(stack.getCount());
            if (accepted <= 0) {
                return stack;
            }
            ItemStack remainder = stack.copy();
            remainder.shrink(accepted);
            return remainder;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || tickets <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, Math.min(tickets, getMaxTickets()));
            if (taken <= 0) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                tickets -= taken;
                setChanged();
            }
            return new ItemStack(ModItems.PEARL_PAPER.get(), taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return getMaxTickets();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(ModItems.PEARL_PAPER.get());
        }
    }
}
