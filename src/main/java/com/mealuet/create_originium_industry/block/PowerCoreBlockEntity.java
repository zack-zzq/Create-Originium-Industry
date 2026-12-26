package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.advancement.COIAdvancements;
import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.config.UiDetailLevel;
import com.mealuet.create_originium_industry.core.a11y.AccessibilityCues;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.perf.PerfProbe;
import com.mealuet.create_originium_industry.core.purest.MeltdownPolicy;
import com.mealuet.create_originium_industry.core.reactor.ReactorFluidHandler;
import com.mealuet.create_originium_industry.core.reactor.ReactorCircuit;
import com.mealuet.create_originium_industry.core.reactor.StabilityMath;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;

/** Simulation lives on the mounted core. Only the separate cross-shaft emits rotation. */
public class PowerCoreBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final String NBT_VERSION = "version";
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

    private int fuelCount;
    private int fuelTicks;
    private double instability;
    private boolean shutdown;
    private double heat;
    private double capacity;
    private double cooling;
    private double stability;
    private static final String KEY = "block.create_originium_industry.originium_power_core.";
    private boolean burning;
    private boolean reversed;
    private boolean generating;
    private String status = "tank";
    private int tankSize;
    private int tankAmount;
    private float syncedRpm;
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
        return new AABB(worldPosition).minmax(new AABB(shaftPos())).inflate(.25);
    }

    private FluidTank supply() {
        if (level == null || isRemoved()) return null;
        var tank = ReactorTank.find(level, worldPosition, outward());
        return tank == null || tank.boiler.isActive() || tank.getTotalTankSize() < 2 ? null : tank.getTankInventory();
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

    public int fuelCount() {
        return fuelCount;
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

    public boolean insertFuel(ItemStack stack, boolean creative) {
        if (stack == null || stack.isEmpty() || !stack.is(COIItems.PUREST_ORIGINIUM.get())) {
            return false;
        }
        if (fuelCount >= 64) {
            return false;
        }
        fuelCount++;
        if (shutdown) {
            shutdown = false;
            instability = 0.0;
        }
        if (!creative) {
            stack.shrink(1);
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
            if ("running".equals(status)) status = "fuel";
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
        if (level == null || level.isClientSide || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        tickReactor(serverLevel);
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
        // Refuse a dry start. Losing cooling mid-burn cuts output immediately
        // but the current fuel still produces heat, dust and a risk of meltdown.
        boolean active = !shutdown && fuelCount > 0 && shaft != null && (ready || burning && fuelTicks > 0);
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
            consumeFuelTick();
            instability = StabilityMath.nextInstability(instability, stability);
            if (COIConfig.reactorMeltdownEnabled()
                    && instability >= COIConfig.reactorMeltdownThreshold()) {
                meltDown(world, loop);
            } else {
                leakUnstableDust(world);
            }
        }
        burning = active && !shutdown && fuelCount > 0 && (fuelTicks > 0 || ready);
        generating = burning && ready;
        if (shaft != null) shaft.drive(outputSpeed());
        if (generating && !wasGenerating) COIAdvancements.powerCoreStarted(world, worldPosition);

        String reason = assemblyStatus(world, tank, shaft, supplied);
        int size = tank == null ? 0 : tank.controller().getTotalTankSize();
        int amount = assembled ? tank.inventory().getFluidAmount() : 0;
        boolean transition = generating != wasGenerating || !reason.equals(status) || size != tankSize;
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

    private String assemblyStatus(ServerLevel world, ReactorTank tank, ReactorShaftBlockEntity shaft, boolean supplied) {
        if (shutdown) return "shutdown";
        if (tank == null) return "tank";
        if (!tank.available()) return "occupied";
        if (shaft == null) return ReactorShaftBlock.clear(world, worldPosition, outward()) ? "shaft" : "blocked";
        if (tank.cooling() <= 0) return "cooler";
        if (!supplied) return "fluid";
        return fuelCount == 0 ? "fuel" : "running";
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

    private Component assemblyHint() {
        if (fuelCount > 0 && ("fuel".equals(status) || "shutdown".equals(status)) && !shutdown) {
            return Component.translatable(KEY + "assembly.loaded", fuelCount);
        }
        return Component.translatable(KEY + "assembly." + status, tankSize, tankAmount, (int) outputSpeed());
    }

    public void sendStatusMessage(ServerPlayer player) {
        player.sendSystemMessage(assemblyHint());
        player.sendSystemMessage(Component.translatable(
                "block.create_originium_industry.originium_power_core.status",
                format(stability),
                format(heat),
                format(capacity),
                format(cooling)
        ));
        player.sendSystemMessage(Component.translatable(
                "block.create_originium_industry.originium_power_core.status.detail",
                fuelCount,
                format(instability),
                shutdown ? Component.translatable("block.create_originium_industry.originium_power_core.shutdown")
                        : Component.translatable(signLangKey())
        ));
    }

    private String signLangKey() {
        return switch (StabilityMath.sign(stability)) {
            case POSITIVE -> "block.create_originium_industry.originium_power_core.sign.positive";
            case ZERO -> "block.create_originium_industry.originium_power_core.sign.zero";
            case NEGATIVE -> "block.create_originium_industry.originium_power_core.sign.negative";
        };
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        appendOriginiumGoggleLines(tooltip);
        return true;
    }

    public void appendOriginiumGoggleLines(List<Component> tooltip) {
        boolean minimal = COIClientOptions.uiDetailLevel() == UiDetailLevel.MINIMAL;
        if (minimal && !AccessibilityCues.showMinimalCriticalCues()) {
            return;
        }
        if (!minimal) {
            tooltip.add(Component.literal("    ").append(assemblyHint()));
            tooltip.add(Component.literal("    ").append(Component.translatable(
                    "block.create_originium_industry.originium_power_core.goggle.s",
                    format(stability)
            )));
            if (COIClientOptions.verboseUi()) {
                tooltip.add(Component.literal("    ").append(Component.translatable(
                        "block.create_originium_industry.originium_power_core.goggle.hcm",
                        format(heat), format(capacity), format(cooling)
                )));
                tooltip.add(Component.literal("    ").append(Component.translatable(
                        "block.create_originium_industry.originium_power_core.goggle.fuel",
                        fuelCount, format(instability)
                )));
            }
        }
        tooltip.add(Component.literal("    ").append(AccessibilityCues.reactorSignLabel(
                StabilityMath.sign(stability),
                signLangKey()
        )));
        if (shutdown) {
            tooltip.add(Component.literal("    ").append(Component.translatable(
                    "block.create_originium_industry.originium_power_core.shutdown"
            )));
        }
        if (instability >= COIConfig.reactorInstabilityWarning()) {
            tooltip.add(Component.literal("    ").append(AccessibilityCues.reactorWarnLabel()));
        }
    }

    private static String format(double value) {
        return String.format("%.1f", value);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putInt(NBT_VERSION, 2);
        tag.putBoolean("Burning", burning);
        tag.putBoolean("Reversed", reversed);
        if (clientPacket) {
            tag.putBoolean("Driving", generating);
            tag.putFloat("OutputRpm", outputSpeed());
            tag.putString("Assembly", status);
            tag.putInt("TankSize", tankSize);
            tag.putInt("TankAmount", tankAmount);
        }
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
        fuelCount = Mth.clamp(tag.getInt(NBT_FUEL), 0, 64);
        fuelTicks = Mth.clamp(tag.getInt(NBT_FUEL_TICKS), 0, COIConfig.reactorFuelTicksPerItem() - 1);
        reversed = tag.getBoolean("Reversed");
        shutdown = tag.getBoolean(NBT_SHUTDOWN);
        if (fuelCount == 0) fuelTicks = 0;
        burning = !shutdown && tag.getBoolean("Burning") && fuelCount > 0;
        generating = burning && clientPacket && tag.getBoolean("Driving");
        syncedRpm = clientPacket ? tag.getFloat("OutputRpm") : 0;
        if (clientPacket) {
            status = tag.getString("Assembly");
            tankSize = tag.getInt("TankSize");
            tankAmount = tag.getInt("TankAmount");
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
