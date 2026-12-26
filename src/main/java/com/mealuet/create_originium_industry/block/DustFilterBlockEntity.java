package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.advancement.COIAdvancements;
import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.config.UiDetailLevel;
import com.mealuet.create_originium_industry.core.oridust.ByproductBuffer;
import com.mealuet.create_originium_industry.core.oridust.DustByproduct;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.IDustPurifier;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.SieveKind;
import com.mealuet.create_originium_industry.core.perf.PerfProbe;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/**
 * Block entity for the Originium Dust Filter.
 * <p>
 * When powered by rotation and loaded with a sieve, absorbs originium dust
 * from the chunk and can capture a neighbouring machine's emission
 * ({@link IDustPurifier}). Sieve has limited durability and is consumed after
 * N cycles. Captured dust may convert into {@code originium_dust} byproduct.
 * <p>
 * Higher rotational speed = faster absorption (speed multiplier up to 4x).
 */
public class DustFilterBlockEntity extends KineticBlockEntity implements IDustPurifier {

    private static final String NBT_HAS_SIEVE = "HasSieve";
    private final IItemHandler feeder = new MachineInput(stack -> {
        var kind = SieveKind.fromStack(stack);
        return kind != null && kind.remaining(stack) > 0;
    }, this::tryInsertSieve);

    private boolean hasSieve = false;
    private int sieveDurability = 0;
    private SieveKind sieveKind = SieveKind.STANDARD;
    private final ByproductBuffer byproduct = new ByproductBuffer();
    /**
     * GameTest-only: stay "spinning" without a kinetic network. Not serialized.
     */
    private boolean testSpinning = false;

    public DustFilterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();

        if (level == null || level.isClientSide) return;
        if (!(level instanceof ServerLevel serverLevel)) return;
        if (!isPurifierActive()) return;

        int interval = COIConfig.FILTER_ABSORPTION_INTERVAL.get();
        if (level.getGameTime() % interval != 0) return;

        absorbAmbient(serverLevel, worldPosition, absorptionPerCycle());
    }

    /** Maximum intake per cycle. A spinning filter without a usable insert absorbs nothing. */
    public int absorptionPerCycle() {
        if (!isPurifierActive()) return 0;
        return Math.max(1, (int) (COIConfig.FILTER_ABSORPTION_RATE.get() * speedMultiplier(getSpeed())));
    }

    // ==================== IDustPurifier ====================

    @Override
    public boolean isPurifierActive() {
        return hasSieve && sieveDurability > 0 && (testSpinning || Math.abs(getSpeed()) > 0);
    }

    @Override
    public double emissionCaptureFactor() {
        return isPurifierActive() ? sieveKind.filterCapture() : 0.0;
    }

    @Override
    public int acceptCapturedDust(int captured) {
        if (captured <= 0 || !hasSieve || isRemoved() || level != null && level.isClientSide) {
            return 0;
        }
        consumeSieveCycle();
        int items = byproduct.add(captured, COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get());
        DustByproduct.deliver(level, worldPosition, items, true);
        notifyUpdate();
        return items;
    }

    @Override
    public int absorbAmbient(ServerLevel level, BlockPos purifierPos, int requested) {
        long start = System.nanoTime();
        try {
            return absorbAmbientInner(level, purifierPos, requested);
        } finally {
            if (level != null) {
                PerfProbe.addFilter(level.getGameTime(), System.nanoTime() - start);
            }
        }
    }

    private int absorbAmbientInner(ServerLevel level, BlockPos purifierPos, int requested) {
        if (level == null || !isPurifierActive() || requested <= 0) {
            return 0;
        }
        ChunkPos chunkPos = WorldSpace.toDustChunk(level, purifierPos);
        int currentDust = OriginiumDustManager.getDust(level, chunkPos);
        int actual = Math.min(requested, currentDust);
        if (actual <= 0) {
            return 0;
        }
        OriginiumDustManager.addDust(level, chunkPos, -actual, DustReason.FILTER);
        acceptCapturedDust(actual);
        COIAdvancements.dustPurified(level, purifierPos);
        return actual;
    }

    private void consumeSieveCycle() {
        if (!hasSieve || sieveDurability <= 0) {
            return;
        }
        sieveDurability--;
        if (sieveDurability <= 0) {
            hasSieve = false;
            sieveDurability = 0;
        }
    }

    // ==================== Sieve Management ====================

    public boolean hasSieve() {
        return hasSieve;
    }

    public SieveKind sieveKind() {
        return hasSieve ? sieveKind : SieveKind.STANDARD;
    }

    public int sieveDurability() {
        return sieveDurability;
    }

    /**
     * Remainder dust stored toward the next {@code originium_dust} item.
     */
    public int byproductStored() {
        return byproduct.stored();
    }

    /**
     * GameTest helper: insert a sieve if needed and treat the filter as spinning
     * without requiring a Create kinetic network.
     */
    public void activatePurifierForGameTest() {
        if (!hasSieve) {
            insertSieve(new ItemStack(COIBlocks.DUST_SIEVE.asItem()));
        }
        testSpinning = true;
        setSpeed(64f);
        setChanged();
    }

    public IItemHandler feeder() {
        return feeder;
    }

    public int comparatorSignal() {
        return hasSieve ? Mth.ceil(15.0 * sieveDurability / sieveKind.durability()) : 0;
    }

    public void insertSieve(ItemStack sieveStack) {
        tryInsertSieve(sieveStack, false);
    }

    /** Manual fitting and automation share the slot and never mutate the caller's stack. */
    boolean tryInsertSieve(ItemStack stack, boolean simulate) {
        if (hasSieve || isRemoved()) return false;
        var kind = SieveKind.fromStack(stack);
        if (kind == null) return false;
        int remaining = kind.remaining(stack);
        if (remaining <= 0) return false;
        if (simulate) return true;
        if (level != null && level.isClientSide) return false;
        hasSieve = true;
        sieveKind = kind;
        sieveDurability = remaining;

        // A recovered process attachment can carry the last fraction of an item.
        // Merge it once, after the slot is occupied, never during simulation.
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (data != null) {
            int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
            int residue = Mth.clamp(data.copyTag().getInt(ByproductBuffer.NBT_KEY), 0, Math.max(0, cost - 1));
            DustByproduct.deliver(level, worldPosition, byproduct.add(residue, cost), true);
        }
        notifyUpdate();
        return true;
    }

    ItemStack installedSieve() {
        if (!hasSieve) return ItemStack.EMPTY;
        var stack = new ItemStack(sieveKind.item());
        sieveKind.pack(stack, sieveDurability, 0);
        return stack;
    }

    public ItemStack removeSieve() {
        var stack = installedSieve();
        if (stack.isEmpty()) return stack;
        hasSieve = false;
        sieveDurability = 0;
        sieveKind = SieveKind.STANDARD;
        notifyUpdate();
        return stack;
    }

    void packResidue(ItemStack filter) {
        if (byproduct.stored() == 0) return;
        var tag = new CompoundTag();
        byproduct.save(tag);
        BlockItem.setBlockEntityData(filter, getType(), tag);
    }

    /**
     * Sends a status message to the player about the filter's current state.
     */
    public void sendStatusMessage(ServerPlayer player) {
        if (hasSieve) {
            int maxDurability = sieveKind.durability();
            int percent = maxDurability > 0 ? (sieveDurability * 100 / maxDurability) : 0;
            player.sendSystemMessage(Component.translatable(
                    "block.create_originium_industry.originium_dust_filter.status",
                    sieveDurability, maxDurability, percent
            ));
        } else {
            player.sendSystemMessage(Component.translatable(
                    "block.create_originium_industry.originium_dust_filter.no_sieve"));
        }

        float speed = Math.abs(getSpeed());
        if (speed > 0) {
            player.sendSystemMessage(Component.translatable(
                    "block.create_originium_industry.originium_dust_filter.speed",
                    String.format("%.0f", speed), String.format("%.1fx", speedMultiplier(speed)), absorptionPerCycle()
            ));
        } else {
            player.sendSystemMessage(Component.translatable(
                    "block.create_originium_industry.originium_dust_filter.no_power"));
        }
    }

    // ==================== Create Goggle Info ====================

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);

        if (COIClientOptions.uiDetailLevel() == UiDetailLevel.MINIMAL) {
            return true;
        }

        if (hasSieve) {
            int maxDurability = sieveKind.durability();
            int percent = maxDurability > 0 ? (sieveDurability * 100 / maxDurability) : 0;
            tooltip.add(Component.literal("    ").append(Component.translatable(
                    "block.create_originium_industry.originium_dust_filter.goggle.sieve",
                    percent
            )));
            if (COIClientOptions.verboseUi()) {
                tooltip.add(Component.literal("    ").append(Component.translatable(
                        "block.create_originium_industry.originium_dust_filter.goggle.sieve_detail",
                        sieveDurability, maxDurability
                )));
            }
        } else {
            tooltip.add(Component.literal("    ").append(Component.translatable(
                    "block.create_originium_industry.originium_dust_filter.goggle.no_sieve"
            )));
        }

        int effectiveRate = absorptionPerCycle();
        if (effectiveRate > 0) {
            tooltip.add(Component.literal("    ").append(Component.translatable(
                    "block.create_originium_industry.originium_dust_filter.goggle.rate",
                    effectiveRate
            )));
        }

        return true;
    }

    /**
     * Absorption speed multiplier from kinetic RPM. Floor 1x so any rotation
     * meets the configured base rate; cap at {@link COIConfig#FILTER_MAX_SPEED_MULTIPLIER}.
     */
    public static double speedMultiplier(float speed) {
        double reference = Math.max(1.0, COIConfig.FILTER_SPEED_REFERENCE.get());
        double max = COIConfig.FILTER_MAX_SPEED_MULTIPLIER.get();
        return Math.max(1.0, Math.min(max, Math.abs(speed) / reference));
    }

    // ==================== Serialization ====================

    @Override
    protected void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(compound, registries, clientPacket);
        compound.putBoolean(NBT_HAS_SIEVE, hasSieve);
        compound.putInt(SieveKind.WEAR_KEY, sieveDurability);
        compound.putString(SieveKind.NBT_KEY, sieveKind.id());
        byproduct.save(compound);
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        sieveKind = SieveKind.fromNbt(compound.getString(SieveKind.NBT_KEY));
        sieveDurability = compound.getBoolean(NBT_HAS_SIEVE)
                ? Mth.clamp(compound.getInt(SieveKind.WEAR_KEY), 0, sieveKind.durability()) : 0;
        hasSieve = sieveDurability > 0;
        byproduct.load(compound);
    }
}
