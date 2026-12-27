package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.config.UiDetailLevel;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchObservable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/** Supercooling pauses the normal charge. No free cold on placement or from legacy durability. */
public class CoolingChamberBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, ThresholdSwitchObservable {
    private static final String KEY = "block.create_originium_industry.originium_cooling_chamber.";
    private final IItemHandler feeder = new MachineInput(
            stack -> CoolingKind.charge(stack).kind() != CoolingKind.IDLE, this::feed);
    private int coolingTicks;
    private int superTicks;
    private long nextFeedSound;

    public CoolingChamberBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public int limit() {
        return 12_000;
    }

    public CoolingKind coolingKind() {
        return superTicks > 0 ? CoolingKind.SUPER : coolingTicks > 0 ? CoolingKind.NORMAL : CoolingKind.IDLE;
    }

    public int remainingTicks() {
        return superTicks > 0 ? superTicks : coolingTicks;
    }

    public double coolingFactor() {
        return coolingKind().coolingFactor();
    }

    public boolean isChamberActive() {
        return remainingTicks() > 0;
    }

    public IItemHandler feeder() {
        return feeder;
    }

    /** Account for a single item. The caller consumes it only after acceptance. */
    public boolean feed(ItemStack stack, boolean simulate) {
        var charge = CoolingKind.charge(stack);
        if (isRemoved() || stack.isEmpty() || charge.kind() == CoolingKind.IDLE) return false;
        boolean blue = charge.kind() == CoolingKind.SUPER;
        int current = blue ? superTicks : coolingTicks;
        if (current + charge.ticks() > limit()) return false;
        if (simulate) return true;
        if (level != null && level.isClientSide) return false;
        CoolingKind previous = coolingKind();
        if (blue) superTicks += charge.ticks();
        else coolingTicks += charge.ticks();
        syncStage();
        if (level instanceof ServerLevel world && (previous != coolingKind() || world.getGameTime() >= nextFeedSound)) {
            // A belt or hopper may top up several times per second.
            nextFeedSound = world.getGameTime() + 12;
            world.playSound(null, worldPosition, blue ? SoundEvents.GLASS_PLACE : SoundEvents.POWDER_SNOW_PLACE,
                    SoundSource.BLOCKS, .7f, (blue ? 1.28f : .95f) + world.random.nextFloat() * .15f);
            if (previous != coolingKind()) {
                // The vanilla snow golem's ambient event has an empty sound list in 1.21.1.
                world.playSound(null, worldPosition, SoundEvents.SNOW_GOLEM_SHOOT, SoundSource.BLOCKS,
                        .48f, blue ? 1.14f : .83f);
                world.sendParticles(ParticleTypes.ITEM_SNOWBALL, worldPosition.getX() + .5, worldPosition.getY() + .64,
                        worldPosition.getZ() + .5, blue ? 12 : 6, .25, .08, .25, .035);
            }
        }
        return true;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level instanceof ServerLevel && getBlockState().getValue(CoolingChamberBlock.COOLING) != coolingKind()) {
            syncStage();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!isChamberActive()) return;
        // Client prediction is limited to the goggles countdown. Only the server changes the block.
        int left = superTicks > 0 ? --superTicks : --coolingTicks;
        if (!(level instanceof ServerLevel world)) return;
        if (left == 0) {
            syncStage();
            world.playSound(null, worldPosition, SoundEvents.POWDER_SNOW_BREAK, SoundSource.BLOCKS,
                    .42f, isChamberActive() ? 1.1f : .76f);
        } else {
            // Plain dirty marking avoids comparator updates or packets every tick.
            world.blockEntityChanged(worldPosition);
            if (left % 200 == 0) sendData();
        }
    }

    private void syncStage() {
        BlockState state = getBlockState();
        if (level instanceof ServerLevel world && state.getValue(CoolingChamberBlock.COOLING) != coolingKind()) {
            world.setBlock(worldPosition, state.setValue(CoolingChamberBlock.COOLING, coolingKind()), Block.UPDATE_ALL);
            world.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
        notifyUpdate();
    }

    private Component stage() {
        return Component.translatable(KEY + coolingKind().getSerializedName());
    }

    private static int seconds(int ticks) {
        return (ticks + 19) / 20;
    }

    // Like the ICE readout, a Threshold Switch measures only the active tier.
    // Queued normal cooling cannot keep a supercooled Basin running.
    @Override public int getMinValue() { return 0; }
    @Override public int getMaxValue() { return seconds(limit()); }
    @Override public int getCurrentValue() { return seconds(remainingTicks()); }

    @Override
    public MutableComponent format(int value) {
        return Component.translatable(KEY + "seconds", value);
    }

    public void sendStatusMessage(ServerPlayer player) {
        player.sendSystemMessage(Component.translatable(KEY + "status",
                stage(), getCurrentValue(), getMaxValue()));
        if (superTicks > 0 && coolingTicks > 0)
            player.sendSystemMessage(Component.translatable(KEY + "queued", seconds(coolingTicks)));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        if (COIClientOptions.uiDetailLevel() == UiDetailLevel.MINIMAL) return true;
        tooltip.add(Component.literal("    ").append(Component.translatable(KEY + "goggle.durability",
                stage(), getCurrentValue())));
        if (COIClientOptions.verboseUi()) {
            tooltip.add(Component.literal("    ").append(Component.translatable(KEY + "goggle.detail",
                    seconds(coolingTicks), seconds(superTicks))));
        }
        boolean tank = level != null && AllBlocks.FLUID_TANK.has(level.getBlockState(worldPosition.above()));
        tooltip.add(Component.literal("    ").append(Component.translatable(getBlockState().getBlock()
                .getDescriptionId() + (tank ? ".goggle.core" : ".goggle.hint"))));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt("version", 2);
        tag.putInt("CoolingTicks", coolingTicks);
        tag.putInt("SuperTicks", superTicks);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        coolingTicks = Mth.clamp(tag.getInt("CoolingTicks"), 0, limit());
        superTicks = Mth.clamp(tag.getInt("SuperTicks"), 0, limit());
    }
}
