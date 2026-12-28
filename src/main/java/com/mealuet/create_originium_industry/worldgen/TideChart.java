package com.mealuet.create_originium_industry.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.MapColor.Brightness;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import java.util.function.Function;

/** A sea-level sketch on a normal, unlocked tracking map. Surveyed terrain replaces the ink as the player travels. */
public final class TideChart {
    private static final int STEP = 4;
    private static final int SIZE = MapItem.IMAGE_WIDTH;
    private static final int GRID = SIZE / STEP + 1;

    private TideChart() {}

    public static ItemStack create(ServerLevel level, BlockPos target, byte zoom) {
        var stack = MapItem.create(level, target.getX(), target.getZ(), zoom, true, true);
        var data = MapItem.getSavedData(stack, level);
        if (data != null) survey(data, level.getSeaLevel(), level::getBiome);
        MapItemSavedData.addTargetDecoration(stack, target, "+", MapDecorationTypes.RED_X);
        return stack;
    }

    /** Sample shared corners, including one extra row and column for the edge of the sheet. */
    public static void survey(MapItemSavedData map, int seaLevel, Function<BlockPos, Holder<Biome>> biomeAt) {
        int[] water = new int[GRID * GRID];
        int[] deep = new int[GRID * GRID];
        int scale = 1 << map.scale;
        var cursor = new BlockPos.MutableBlockPos();
        for (int z = 0; z < GRID; z++) {
            for (int x = 0; x < GRID; x++) {
                var biome = biomeAt.apply(cursor.set(map.centerX + (x * STEP - SIZE / 2) * scale,
                        seaLevel, map.centerZ + (z * STEP - SIZE / 2) * scale));
                int i = x + z * GRID;
                water[i] = biome.is(BiomeTags.WATER_ON_MAP_OUTLINES) ? 1 : 0;
                deep[i] = biome.is(BiomeTags.IS_DEEP_OCEAN) ? 1 : 0;
            }
        }
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                int wet = coverage(water, x, z);
                boolean offshore = coverage(deep, x, z) >= 8;
                map.setColor(x, z, ink(wet, offshore, x, z));
            }
        }
    }

    /** Bilinear coverage of one four-pixel cell, expressed in sixteenths. */
    private static int coverage(int[] grid, int x, int z) {
        int i = x / STEP + z / STEP * GRID;
        int u = x % STEP, v = z % STEP;
        int north = grid[i] * (STEP - u) + grid[i + 1] * u;
        int south = grid[i + GRID] * (STEP - u) + grid[i + GRID + 1] * u;
        return north * (STEP - v) + south * v;
    }

    private static byte ink(int water, boolean deep, int x, int z) {
        if (water == 0) return 0; // Bare parchment.
        if (water < 5) return MapColor.WOOD.getPackedId(Brightness.NORMAL);
        if (water < 9) return MapColor.COLOR_BROWN.getPackedId(Brightness.LOW);
        if (water < 13) return MapColor.DIAMOND.getPackedId(Brightness.NORMAL);
        if (water < 16) return MapColor.WARPED_STEM.getPackedId(Brightness.HIGH);
        boolean ripple = z % 6 == 1 && (x + z / 6 * 7) % 15 < 4;
        if (deep) return MapColor.COLOR_CYAN.getPackedId(ripple ? Brightness.NORMAL : Brightness.LOWEST);
        return MapColor.WARPED_STEM.getPackedId(ripple ? Brightness.HIGH : Brightness.LOW);
    }
}
