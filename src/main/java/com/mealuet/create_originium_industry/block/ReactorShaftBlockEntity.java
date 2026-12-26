package com.mealuet.create_originium_industry.block;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class ReactorShaftBlockEntity extends GeneratingKineticBlockEntity {
    private float drive;
    private boolean checked;

    public ReactorShaftBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public float getGeneratedSpeed() {
        return drive;
    }

    void drive(float rpm) {
        if (checked && drive == rpm) return;
        drive = rpm;
        checked = true;
        updateGeneratedRotation();
    }

    @Override
    public void tick() {
        if (level instanceof ServerLevel world) {
            Direction toCore = getBlockState().getValue(ReactorShaftBlock.TO_CORE);
            BlockPos pos = worldPosition.relative(toCore, 2);
            if (!world.hasChunkAt(pos)) {
                // No speculative power or forced chunk load across the boundary.
                drive(0);
            } else if (world.getBlockEntity(pos) instanceof PowerCoreBlockEntity core
                    && core.outward() == toCore.getOpposite()
                    && ReactorShaftBlock.compatible(getBlockState(), core.outward())
                    && ReactorShaftBlock.clear(world, pos, core.outward())) {
                drive(core.outputSpeed());
            } else {
                ReactorShaftBlock.release(world, pos, toCore.getOpposite());
                return;
            }
        }
        super.tick();
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean packet) {
        super.write(tag, registries, packet);
        if (packet) tag.putFloat("Drive", drive);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean packet) {
        super.read(tag, registries, packet);
        // Never resurrect a generator from a saved speed without its loaded core.
        drive = packet ? tag.getFloat("Drive") : 0;
        checked = false;
    }
}
