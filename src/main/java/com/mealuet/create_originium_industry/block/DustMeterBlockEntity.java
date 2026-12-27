package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.config.UiDetailLevel;
import com.mealuet.create_originium_industry.core.a11y.AccessibilityCues;
import com.mealuet.create_originium_industry.core.oridust.DustDial;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.ProtectionHooks;
import com.mealuet.create_originium_industry.core.oridust.VisibleDust;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.function.Supplier;

/**
 * Server-accurate dust readout. Comparator uses the BE snapshot.
 * Goggles and the dial use {@link com.mealuet.create_originium_industry.core.oridust.VisibleDust}
 * with HUD and debug so two players looking at the same chunk agree after nearby sync.
 */
public class DustMeterBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {

    private static final String NBT_DUST = "Dust";
    private static final String KEY = "block.create_originium_industry.originium_dust_meter.goggle.";
    private static Supplier<Player> viewer = () -> null;
    private int syncedDust;
    private DustDial dial;

    /** Install the client player lookup without loading client classes on a server. */
    public static void setLocalViewer(Supplier<Player> lookup) {
        viewer = lookup;
    }

    public DustMeterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(COIConfig.meterSyncInterval());
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        refreshFromServer();
    }

    @Override
    public void tick() {
        super.tick();
        if (level != null && level.isClientSide) {
            float target = dialTarget();
            if (dial == null) dial = new DustDial(target);
            else dial.tick(target);
        }
    }

    private float dialTarget() {
        // Ponder stages risk states in a virtual level with no live chunk readings.
        if (isVirtual()) return (getBlockState().getValue(DustMeterBlock.RISK).ordinal() + .5f) / 5;
        return DustLevel.deflection(displayedDust());
    }

    public float dialPosition(float partialTicks) {
        return dial == null ? dialTarget() : dial.sample(partialTicks);
    }

    public int syncedDust() {
        return syncedDust;
    }

    /**
     * Value shown to players in the goggle tooltip. Server is SavedData;
     * client prefers the nearby sync cache and falls back to the BE snapshot.
     */
    public int displayedDust() {
        if (level == null) {
            return syncedDust;
        }
        return VisibleDust.chunkDustOrFallback(level, WorldSpace.toDustChunk(level, worldPosition), syncedDust);
    }

    public DustLevel risk() {
        return DustLevel.fromDust(displayedDust());
    }

    public int protectionPercent() {
        Player player = level != null && level.isClientSide ? viewer.get() : null;
        return player == null ? 0 : ProtectionHooks.exposureReductionPercent(player);
    }

    public int comparatorSignal() {
        int full = Math.max(1, COIConfig.METER_COMPARATOR_FULL_DUST.get());
        return Mth.clamp(Mth.ceil(syncedDust * 15.0 / full), 0, 15);
    }

    /** Keep redstone and other automation independent of animation and viewing players. */
    public void refreshFromServer() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        int dust = OriginiumDustManager.getDustAt(serverLevel, worldPosition);
        DustLevel risk = DustLevel.fromDust(dust);
        BlockState state = getBlockState();
        // A legacy snapshot can match the reading while its block still shows the default risk.
        if (state.getValue(DustMeterBlock.RISK) != risk) {
            serverLevel.setBlock(worldPosition, state.setValue(DustMeterBlock.RISK, risk), Block.UPDATE_CLIENTS);
        }
        if (dust == syncedDust) {
            return;
        }
        int previousSignal = comparatorSignal();
        syncedDust = dust;
        notifyUpdate();
        if (previousSignal != comparatorSignal()) {
            serverLevel.updateNeighbourForOutputSignal(worldPosition, state.getBlock());
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        int dust = displayedDust();
        var risk = AccessibilityCues.dustRiskLabel(DustLevel.fromDust(dust));
        if (COIClientOptions.uiDetailLevel() != UiDetailLevel.MINIMAL) {
            tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()
                    .withStyle(ChatFormatting.GOLD)));
        }
        tooltip.add(Component.literal("    ").append(Component.translatable(KEY + "dust",
                Component.literal(Integer.toString(dust)).withStyle(ChatFormatting.AQUA))
                .withStyle(ChatFormatting.GRAY)).append("  ").append(risk));
        if (sneaking || COIClientOptions.verboseUi()) {
            tooltip.add(Component.literal("    ").append(Component.translatable(KEY + "protection",
                    Component.literal(protectionPercent() + "%").withStyle(ChatFormatting.AQUA))
                    .withStyle(ChatFormatting.GRAY)));
        }
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt(NBT_DUST, syncedDust);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        syncedDust = Math.max(0, tag.getInt(NBT_DUST));
        if (clientPacket && hasLevel() && level != null && level.isClientSide) {
            VisibleDust.applyClientDust(
                    new long[] {WorldSpace.toDustChunk(level, worldPosition).toLong()},
                    new int[] {syncedDust}
            );
        }
    }
}
