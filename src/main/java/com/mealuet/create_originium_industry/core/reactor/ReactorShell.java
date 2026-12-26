package com.mealuet.create_originium_industry.core.reactor;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

import javax.annotation.Nullable;

/** Bounds of one formed Create tank, with face coordinates in Minecraft's default UV orientation. */
public record ReactorShell(BlockPos owner, BlockPos origin, int width, int height) {
    public static final int LEFT = 1;
    public static final int RIGHT = 2;
    public static final int TOP = 4;
    public static final int BOTTOM = 8;
    public static final int HIDDEN = -1;

    /** The owner polls its existing controller every tick. Reuse unchanged bounds. */
    public static ReactorShell of(BlockPos core, FluidTankBlockEntity tank, @Nullable ReactorShell current) {
        if (current != null && current.owner.equals(core) && current.origin.equals(tank.getBlockPos())
                && current.width == tank.getWidth() && current.height == tank.getHeight()) return current;
        return new ReactorShell(core.immutable(), tank.getBlockPos(), tank.getWidth(), tank.getHeight());
    }

    /** Sent only in the owning core's update tag. No tank or world save fields. */
    public void write(CompoundTag tag) {
        tag.putLong("VesselOrigin", origin.asLong());
        tag.putInt("VesselWidth", width);
    }

    @Nullable
    public static ReactorShell read(CompoundTag tag, BlockPos core, Direction outward, int volume) {
        int width = tag.getInt("VesselWidth");
        if (volume < 2 || width < 1 || width > FluidTankBlockEntity.getMaxSize() || volume % (width * width) != 0
                || !tag.contains("VesselOrigin")) return null;
        int height = volume / (width * width);
        if (height > FluidTankBlockEntity.getMaxHeight()) return null;
        var shell = new ReactorShell(core, BlockPos.of(tag.getLong("VesselOrigin")), width, height);
        return !shell.contains(core) && shell.contains(core.relative(outward.getOpposite())) ? shell : null;
    }

    public boolean contains(BlockPos pos) {
        int x = pos.getX() - origin.getX();
        int y = pos.getY() - origin.getY();
        int z = pos.getZ() - origin.getZ();
        return x >= 0 && x < width && z >= 0 && z < width && y >= 0 && y < height;
    }

    /** Bitmask of exposed edges, also the index in the 4 by 4 texture sheet. */
    public int tile(BlockPos pos, Direction face) {
        if (!contains(pos)) return HIDDEN;
        int x = pos.getX() - origin.getX();
        int y = pos.getY() - origin.getY();
        int z = pos.getZ() - origin.getZ();
        int last = width - 1;
        int top = height - 1;
        return switch (face) {
            case NORTH -> z == 0 ? edges(last - x, top - y, top) : HIDDEN;
            case SOUTH -> z == last ? edges(x, top - y, top) : HIDDEN;
            case WEST -> x == 0 ? edges(z, top - y, top) : HIDDEN;
            case EAST -> x == last ? edges(last - z, top - y, top) : HIDDEN;
            case UP -> y == top ? edges(x, z, last) : HIDDEN;
            case DOWN -> y == 0 ? edges(x, last - z, last) : HIDDEN;
        };
    }

    private int edges(int u, int v, int lastRow) {
        return (u == 0 ? LEFT : 0) | (u == width - 1 ? RIGHT : 0)
                | (v == 0 ? TOP : 0) | (v == lastRow ? BOTTOM : 0);
    }
}
