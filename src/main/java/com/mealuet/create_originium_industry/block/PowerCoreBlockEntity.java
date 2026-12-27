package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.advancement.COIAdvancements;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.perf.PerfProbe;
import com.mealuet.create_originium_industry.core.purest.MeltdownPolicy;
import com.mealuet.create_originium_industry.core.reactor.ReactorFluidHandler;
import com.mealuet.create_originium_industry.core.reactor.ReactorCircuit;
import com.mealuet.create_originium_industry.core.reactor.ReactorShell;
import com.mealuet.create_originium_industry.core.reactor.StabilityMath;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchObservable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;

/** Simulation lives on the mounted core. Only the separate cross-shaft emits rotation. */
public class PowerCoreBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation,
        ThresholdSwitchObservable, TransformableBlockEntity {
    private static final int FUEL_LIMIT = 64;
    static final int CONDENSATE_CAPACITY = 2400;
    private static final int CONDENSATE_BATCH = 100;
    private static final String NBT_VERSION = "version";
    private static final String NBT_REVERSED = "Reversed";
    private static final String NBT_FUEL = "FuelCount";
    private static final String NBT_FUEL_TICKS = "FuelTicks";
    private static final String NBT_INSTABILITY = "Instability";
    private static final String NBT_SHUTDOWN = "Shutdown";
    private static final String NBT_HEAT = "Heat";
    private static final String NBT_CAPACITY = "Capacity";
    private static final String NBT_COOLING = "Cooling";
    private static final String NBT_STABILITY = "Stability";
    private static final String NBT_COOLANT = "Coolant";
    private static final String NBT_WATER = "Water";
    private static final String NBT_HOT_WATER = "HotWater";

    private final FluidTank coolant = new TypedTank(() -> COIFluids.ORIGINIUM_COOLANT.getSource());
    private final FluidTank water = new TypedTank(() -> Fluids.WATER);
    private final FluidTank hotWater = new TypedTank(() -> COIFluids.HOT_WATER.getSource());
    private final ReactorFluidHandler fluids = new ReactorFluidHandler(coolant, water, hotWater, this::supply);

    private final IItemHandler feeder = new MachineInput(PowerCoreBlockEntity::isFuel, this::feedAutomatically);

    private int condensate;
    private int condensationProgress;
    private int fuelCount;
    private int fuelTicks;
    private double instability;
    private boolean shutdown;
    private double heat;
    private double capacity;
    private double cooling;
    private double stability;
    private boolean burning;
    private boolean reversed;
    private boolean generating;
    private String status = "tank";
    private int tankSize;
    private int tankAmount;
    private ReactorShell shell;
    private ReactorShell renderedShell;
    private float syncedRpm;
    private int syncedBurnSeconds;
    private boolean simulating;

    public PowerCoreBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public Direction outward() {
        return getBlockState().getValue(PowerCoreBlock.FACING);
    }

    public BlockPos shaftPos() {
        return worldPosition.relative(outward(), 2);
    }

    @Override
    protected AABB createRenderBoundingBox() {
        var box = new AABB(worldPosition).minmax(new AABB(shaftPos()));
        if (shell != null) {
            int side = shell.width() - 1;
            box = box.minmax(new AABB(shell.origin()).expandTowards(side, shell.height() - 1, side));
        }
        return box.inflate(.5);
    }

    private FluidTank supply() {
        if (level == null || isRemoved()) return null;
        var tank = ReactorTank.find(level, worldPosition, outward());
        return tank == null || tank.boiler.isActive() || tank.getTotalTankSize() < 2 ? null : tank.getTankInventory();
    }

    @Override
    public void transform(BlockEntity blockEntity, StructureTransform transform) {
        if (!(level instanceof SchematicLevel)) return;
        var shaft = level.getBlockState(shaftPos());
        if (!ReactorShaftBlock.compatible(shaft, outward())) return;
        // Create has already moved both blocks. Map the new positive shaft end
        // back into the original build. A reflection also reverses handedness.
        var axis = shaft.getValue(ReactorShaftBlock.AXIS);
        var positive = Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        BlockPos before = transform.unapplyWithoutOffset(BlockPos.ZERO.relative(positive));
        boolean inverted = before.getX() < 0 || before.getY() < 0 || before.getZ() < 0;
        boolean mirrored = transform.mirror != null && transform.mirror != Mirror.NONE;
        if (inverted != mirrored) reversed = !reversed;
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        // Carry the wrench setting through a schematic, never fuel, fluids or heat.
        super.writeSafe(tag, registries);
        tag.putBoolean(NBT_REVERSED, reversed);
    }

    public void reverse() {
        reversed = !reversed;
        refreshShaft();
        notifyUpdate();
    }

    public boolean isRunning() {
        return burning;
    }

    public boolean isGenerating() {
        return generating;
    }

    public float outputSpeed() {
        if (!generating) return 0;
        if (level != null && level.isClientSide) return syncedRpm;
        float rpm = COIConfig.reactorGeneratedRpm();
        return reversed ? -rpm : rpm;
    }

    private void refreshShaft() {
        if (level instanceof ServerLevel world && world.hasChunkAt(shaftPos())
                && ReactorShaftBlock.belongsTo(world.getBlockState(shaftPos()), outward())
                && world.getBlockEntity(shaftPos()) instanceof ReactorShaftBlockEntity shaft) {
            shaft.drive(outputSpeed());
        }
    }

    private ReactorCircuit circuit(FluidTank main) {
        return new ReactorCircuit(main, coolant, water, hotWater);
    }

    public double attachedChamberCooling() {
        var tank = level instanceof ServerLevel world ? ReactorTank.inspect(world, worldPosition, outward()) : null;
        return tank == null || !tank.available() ? 0 : tank.cooling();
    }

    @Override
    public void destroy() {
        super.destroy();
        if (!(level instanceof ServerLevel world)) return;
        int intact = fuelCount - (fuelTicks > 0 ? 1 : 0);
        if (intact > 0) Block.popResource(world, worldPosition, COIItems.PUREST_ORIGINIUM.asStack(intact));
        fuelCount = 0;
    }

    public ReactorFluidHandler fluidHandler() {
        return fluids;
    }

    public FluidTank coolantTank() {
        return coolant;
    }

    public FluidTank waterTank() {
        return water;
    }

    public FluidTank hotWaterTank() {
        return hotWater;
    }

    public int condensate() {
        return condensate;
    }

    int drawCondensate(int request, boolean simulate) {
        int amount = Math.min(Math.max(0, request), condensate);
        if (amount > 0 && !simulate && level instanceof ServerLevel) {
            condensate -= amount;
            setChanged();
        }
        return amount;
    }

    /** Meter only stable ticks. A full header vents new exhaust without stalling the engine. */
    private void condense() {
        int period = COIConfig.reactorFuelTicksPerItem();
        condensationProgress += CONDENSATE_CAPACITY / CONDENSATE_BATCH;
        int batches = condensationProgress / period;
        condensationProgress %= period;
        condensate = Math.min(CONDENSATE_CAPACITY, condensate + batches * CONDENSATE_BATCH);
    }

    public int fuelCount() {
        return fuelCount;
    }

    /** Exclude the selected charge, even on rollover or when a partly spent charge loses its shaft. */
    public int fuelReserve() {
        return Math.max(0, fuelCount - (burning || fuelTicks > 0 ? 1 : 0));
    }

    @Override public int getMinValue() { return 0; }
    @Override public int getMaxValue() { return FUEL_LIMIT; }
    @Override public int getCurrentValue() { return fuelReserve(); }

    @Override
    public MutableComponent format(int value) {
        return Component.translatable("block.create_originium_industry.originium_power_core.reserve", value);
    }

    /** Round up so an active burn never reads as zero. Clients use the server's configured period. */
    public int burnSeconds() {
        if (!burning) return 0;
        if (level != null && level.isClientSide) return syncedBurnSeconds;
        return Math.ceilDiv(Math.max(1, COIConfig.reactorFuelTicksPerItem() - fuelTicks), 20);
    }

    public double instability() {
        return instability;
    }

    public boolean shutdown() {
        return shutdown;
    }

    public StabilityMath.Snapshot snapshot() {
        return new StabilityMath.Snapshot(heat, capacity, cooling, stability);
    }

    /** Preserve only the internal product buffers on a mined or wrenched core. */
    void packBuffers(ItemStack stack) {
        if (level == null) return;
        CompoundTag tag = new CompoundTag();
        var registries = level.registryAccess();
        if (!coolant.isEmpty()) tag.put(NBT_COOLANT, coolant.writeToNBT(registries, new CompoundTag()));
        if (!water.isEmpty()) tag.put(NBT_WATER, water.writeToNBT(registries, new CompoundTag()));
        if (!hotWater.isEmpty()) tag.put(NBT_HOT_WATER, hotWater.writeToNBT(registries, new CompoundTag()));
        if (!tag.isEmpty()) BlockItem.setBlockEntityData(stack, getType(), tag);
    }

    public IItemHandler feeder() {
        return feeder;
    }

    private static boolean isFuel(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(COIItems.PUREST_ORIGINIUM.get());
    }

    /** Loading by hand acknowledges a trip. A hopper must never reset a damaged reactor. */
    public boolean insertFuel(ItemStack stack, boolean creative) {
        if (!acceptFuel(stack, false)) return false;
        if (!creative) stack.shrink(1);
        return true;
    }

    boolean feedAutomatically(ItemStack stack, boolean simulate) {
        return !shutdown && acceptFuel(stack, simulate);
    }

    private boolean acceptFuel(ItemStack stack, boolean simulate) {
        if (!isFuel(stack) || isRemoved() || fuelCount >= FUEL_LIMIT) return false;
        if (simulate) return true;
        if (level != null && level.isClientSide) return false;
        fuelCount++;
        if (shutdown) {
            shutdown = false;
            instability = 0.0;
        }
        notifyUpdate();
        return true;
    }

    public ItemStack extractFuel() {
        if (fuelCount <= 0) {
            return ItemStack.EMPTY;
        }
        // Withdraw unused items first. Quenching the burning item stops the
        // engine but must not mint a fresh fuel item in a second reactor.
        boolean spent = --fuelCount == 0 && fuelTicks > 0;
        if (fuelCount == 0) {
            fuelTicks = 0;
            generating = burning = false;
            if ("running".equals(status) || "stopping".equals(status) || "held".equals(status)) status = "fuel";
        }
        notifyUpdate();
        refreshShaft();
        return spent ? ItemStack.EMPTY : COIItems.PUREST_ORIGINIUM.asStack();
    }

    /**
     * Debug / GameTest: reset instability and clear shutdown without consuming fuel.
     */
    public void forceStabilize() {
        shutdown = false;
        instability = 0.0;
        notifyUpdate();
    }

    /**
     * GameTest helper: load fuel, fluids, and optional pre-set instability.
     */
    public void configureForGameTest(int fuel, int coolantMb, int waterMb, int hotMb, double startingInstability) {
        condensate = condensationProgress = 0;
        this.fuelCount = Math.max(0, fuel);
        this.fuelTicks = 0;
        this.shutdown = false;
        this.instability = Math.max(0.0, startingInstability);
        int cap = COIConfig.reactorTankCapacity();
        coolant.setFluid(coolantMb <= 0 ? FluidStack.EMPTY : fluidOf(COIFluids.ORIGINIUM_COOLANT.getSource(), Math.min(cap, coolantMb)));
        water.setFluid(waterMb <= 0 ? FluidStack.EMPTY : fluidOf(Fluids.WATER, Math.min(cap, waterMb)));
        hotWater.setFluid(hotMb <= 0 ? FluidStack.EMPTY : fluidOf(COIFluids.HOT_WATER.getSource(), Math.min(cap, hotMb)));
        generating = burning = false;
        setChanged();
    }

    @Override
    public void tick() {
        super.tick();
        if (level instanceof ServerLevel world) tickReactor(world);
        else if (level != null && level.isClientSide && shell != renderedShell) applyShell(shell);
    }

    @Nullable
    public ReactorShell shell() {
        return shell;
    }

    private void applyShell(@Nullable ReactorShell next) {
        if (level == null || !level.isClientSide || Objects.equals(renderedShell, next)) return;
        ReactorJackets.replace(level, renderedShell, next);
        renderedShell = next;
        invalidateRenderBoundingBox();
    }

    @Override
    public void invalidate() {
        applyShell(null);
        super.invalidate();
    }

    /**
     * Server simulation step. GameTests may call this directly.
     */
    public void tickReactor(ServerLevel serverLevel) {
        long start = System.nanoTime();
        try {
            simulating = true;
            tickReactorInner(serverLevel);
        } finally {
            simulating = false;
            PerfProbe.addReactor(serverLevel.getGameTime(), System.nanoTime() - start);
        }
    }

    private void tickReactorInner(ServerLevel world) {
        var tank = ReactorTank.inspect(world, worldPosition, outward());
        boolean assembled = tank != null && tank.available();
        var face = outward();
        ReactorShaftBlockEntity shaft = assembled ? ReactorShaftBlock.connect(world, worldPosition, face) : null;
        if (shaft == null) ReactorShaftBlock.release(world, worldPosition, face);

        var loop = circuit(assembled ? tank.inventory() : null);
        boolean supplied = loop.supplied();
        double cold = assembled ? tank.cooling() : 0;
        boolean ready = shaft != null && cold > 0 && supplied;
        // Redstone inhibits ignition. A charge already burning still needs cooling,
        // including when rotation has stopped after a loss of coolant.
        boolean held = world.hasNeighborSignal(worldPosition);
        boolean canIgnite = ready && !held;
        boolean active = !shutdown && fuelCount > 0 && shaft != null && (canIgnite || burning && fuelTicks > 0);
        var current = loop.amounts();
        var snap = StabilityMath.compute(active, true,
                current.coolant(), current.water(), current.hotWater(), cold);
        boolean changed = active || heat != snap.heat() || capacity != snap.capacity()
                || cooling != snap.cooling() || stability != snap.stability();
        heat = snap.heat();
        capacity = snap.capacity();
        cooling = snap.cooling();
        stability = snap.stability();

        boolean wasGenerating = generating;
        if (active) {
            loop.convert(current, stability);
            if (ready && stability >= 0) condense();
            consumeFuelTick();
            instability = StabilityMath.nextInstability(instability, stability);
            if (COIConfig.reactorMeltdownEnabled()
                    && instability >= COIConfig.reactorMeltdownThreshold()) {
                meltDown(world, loop);
            } else {
                leakUnstableDust(world);
            }
        }
        burning = active && !shutdown && fuelCount > 0 && (fuelTicks > 0 || canIgnite);
        generating = burning && ready;
        if (shaft != null) shaft.drive(outputSpeed());
        if (generating && !wasGenerating) COIAdvancements.powerCoreStarted(world, worldPosition);

        String reason = assemblyStatus(world, tank, shaft, supplied, held);
        int size = tank == null ? 0 : tank.controller().getTotalTankSize();
        int amount = assembled ? tank.inventory().getFluidAmount() : 0;
        var nextShell = assembled ? ReactorShell.of(worldPosition, tank.controller(), shell) : null;
        boolean transition = generating != wasGenerating || !reason.equals(status) || size != tankSize
                || !Objects.equals(shell, nextShell);
        shell = nextShell;
        changed |= amount != tankAmount;
        status = reason;
        tankSize = size;
        tankAmount = amount;
        var indicator = WorkshopIndicator.forCore(shutdown, burning, stability, instability);
        var state = getBlockState();
        if (state.getValue(PowerCoreBlock.INDICATOR) != indicator) {
            world.setBlock(worldPosition, state.setValue(PowerCoreBlock.INDICATOR, indicator), Block.UPDATE_CLIENTS);
            transition = true;
        }
        if (transition || (changed && (!active || world.getGameTime() % 10 == 0))) {
            notifyUpdate();
        } else if (changed) {
            world.blockEntityChanged(worldPosition);
        }
    }

    private String assemblyStatus(ServerLevel world, ReactorTank tank, ReactorShaftBlockEntity shaft,
                                  boolean supplied, boolean held) {
        if (shutdown) return "shutdown";
        if (tank == null) return "tank";
        if (!tank.available()) return "occupied";
        if (shaft == null) return ReactorShaftBlock.clear(world, worldPosition, outward()) ? "shaft" : "blocked";
        if (!tank.hasCooler()) return "install_cooler";
        if (tank.cooling() <= 0) return "cooler";
        if (!supplied) return "fluid";
        if (fuelCount == 0) return "fuel";
        if (held) return burning ? "stopping" : "held";
        return "running";
    }

    private void consumeFuelTick() {
        fuelTicks++;
        int period = Math.max(1, COIConfig.reactorFuelTicksPerItem());
        if (fuelTicks >= period) {
            fuelTicks = 0;
            fuelCount = Math.max(0, fuelCount - 1);
        }
    }

    private void leakUnstableDust(ServerLevel serverLevel) {
        if (StabilityMath.sign(stability) != StabilityMath.Sign.NEGATIVE) {
            return;
        }
        if (serverLevel.getGameTime() % 20 != 0) {
            return;
        }
        int leak = COIConfig.reactorUnstableDustPerSecond();
        if (leak > 0) {
            OriginiumDustManager.addDustAt(serverLevel, worldPosition, leak, DustReason.REACTOR);
        }
    }

    public void triggerMeltdown(ServerLevel world) {
        var tank = ReactorTank.inspect(world, worldPosition, outward());
        meltDown(world, circuit(tank != null && tank.available() ? tank.inventory() : null));
        refreshShaft();
        notifyUpdate();
    }

    private void meltDown(ServerLevel world, ReactorCircuit loop) {
        if (shutdown || MeltdownPolicy.explodesBlocks() || MeltdownPolicy.spawnsTnt()) return;
        MeltdownPolicy.dumpDust(world, worldPosition);
        MeltdownPolicy.leakMolten(world, worldPosition, fuelCount);
        fuelCount = 0;
        fuelTicks = 0;
        condensate = condensationProgress = 0;
        shutdown = true;
        generating = burning = false;
        instability = 0.0;
        loop.dumpHeat();
        COIAdvancements.powerCoreMeltdown(world, worldPosition);
    }

    private static FluidStack fluidOf(net.minecraft.world.level.material.Fluid fluid, int amount) {
        return new FluidStack(fluid, amount);
    }

    public int comparatorSignal() {
        if (!burning || shutdown) {
            return 0;
        }
        double h = Math.max(1.0, heat);
        return Mth.clamp((int) Math.round((stability / h + 1.0) * 7.5), 0, 15);
    }

    private ReactorReadout readout() {
        return new ReactorReadout(this, status, tankSize, tankAmount);
    }

    public void sendStatusMessage(ServerPlayer player) {
        readout().sendTo(player);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        int before = tooltip.size();
        appendOriginiumGoggleLines(tooltip);
        return tooltip.size() > before;
    }

    public void appendOriginiumGoggleLines(List<Component> tooltip) {
        readout().appendGoggles(tooltip, false);
    }

    boolean appendVesselGoggles(List<Component> tooltip) {
        int before = tooltip.size();
        readout().appendGoggles(tooltip, true);
        return tooltip.size() > before;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt(NBT_VERSION, 2);
        tag.putBoolean("Burning", burning);
        tag.putBoolean(NBT_REVERSED, reversed);
        if (clientPacket) {
            tag.putBoolean("Driving", generating);
            tag.putFloat("OutputRpm", outputSpeed());
            tag.putInt("BurnSeconds", burnSeconds());
            tag.putString("Assembly", status);
            tag.putInt("TankSize", tankSize);
            tag.putInt("TankAmount", tankAmount);
            if (shell != null) shell.write(tag);
        }
        tag.putInt("Condensate", condensate);
        tag.putInt("CondensationProgress", condensationProgress);
        tag.putInt(NBT_FUEL, fuelCount);
        tag.putInt(NBT_FUEL_TICKS, fuelTicks);
        tag.putDouble(NBT_INSTABILITY, instability);
        tag.putBoolean(NBT_SHUTDOWN, shutdown);
        tag.putDouble(NBT_HEAT, heat);
        tag.putDouble(NBT_CAPACITY, capacity);
        tag.putDouble(NBT_COOLING, cooling);
        tag.putDouble(NBT_STABILITY, stability);
        tag.put(NBT_COOLANT, coolant.writeToNBT(registries, new CompoundTag()));
        tag.put(NBT_WATER, water.writeToNBT(registries, new CompoundTag()));
        tag.put(NBT_HOT_WATER, hotWater.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        fuelCount = Mth.clamp(tag.getInt(NBT_FUEL), 0, FUEL_LIMIT);
        fuelTicks = Mth.clamp(tag.getInt(NBT_FUEL_TICKS), 0, COIConfig.reactorFuelTicksPerItem() - 1);
        reversed = tag.getBoolean(NBT_REVERSED);
        shutdown = tag.getBoolean(NBT_SHUTDOWN);
        condensate = shutdown ? 0 : Mth.clamp(tag.getInt("Condensate"), 0, CONDENSATE_CAPACITY);
        condensationProgress = shutdown ? 0 : Mth.clamp(tag.getInt("CondensationProgress"), 0,
                COIConfig.reactorFuelTicksPerItem() - 1);
        if (fuelCount == 0) fuelTicks = 0;
        burning = !shutdown && tag.getBoolean("Burning") && fuelCount > 0;
        generating = burning && clientPacket && tag.getBoolean("Driving");
        syncedRpm = clientPacket ? tag.getFloat("OutputRpm") : 0;
        syncedBurnSeconds = clientPacket ? Math.max(0, tag.getInt("BurnSeconds")) : 0;
        if (clientPacket) {
            status = tag.getString("Assembly");
            tankSize = tag.getInt("TankSize");
            tankAmount = tag.getInt("TankAmount");
            var next = ReactorShell.read(tag, worldPosition, outward(), tankSize);
            if (!Objects.equals(shell, next)) {
                shell = next;
                applyShell(shell);
            }
        }
        instability = tag.getDouble(NBT_INSTABILITY);
        heat = tag.getDouble(NBT_HEAT);
        capacity = tag.getDouble(NBT_CAPACITY);
        cooling = tag.getDouble(NBT_COOLING);
        stability = tag.getDouble(NBT_STABILITY);
        if (tag.contains(NBT_COOLANT)) {
            coolant.readFromNBT(registries, tag.getCompound(NBT_COOLANT));
        }
        if (tag.contains(NBT_WATER)) {
            water.readFromNBT(registries, tag.getCompound(NBT_WATER));
        }
        if (tag.contains(NBT_HOT_WATER)) {
            hotWater.readFromNBT(registries, tag.getCompound(NBT_HOT_WATER));
        }
        int cap = COIConfig.reactorTankCapacity();
        coolant.setCapacity(cap);
        water.setCapacity(cap);
        hotWater.setCapacity(cap);
    }

    private final class TypedTank extends FluidTank {
        private final java.util.function.Supplier<net.minecraft.world.level.material.Fluid> type;

        private TypedTank(java.util.function.Supplier<net.minecraft.world.level.material.Fluid> type) {
            super(COIConfig.reactorTankCapacity());
            this.type = type;
        }

        @Override
        public boolean isFluidValid(FluidStack stack) {
            return stack != null && !stack.isEmpty() && stack.getFluid().isSame(type.get());
        }

        @Override
        protected void onContentsChanged() {
            // Simulation coalesces the three buffer notifications on its own schedule.
            if (!simulating && level instanceof ServerLevel) notifyUpdate();
        }
    }
}
