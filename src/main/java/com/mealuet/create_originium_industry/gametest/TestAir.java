package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.core.oridust.Oridust;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/** Give a synchronous equipment test clean air and restore its chunk after the assertions. */
final class TestAir implements AutoCloseable {
    private final ServerLevel level;
    private final ChunkPos chunk;
    private final int saved;

    TestAir(ServerLevel level, BlockPos pos) {
        this.level = level;
        chunk = new ChunkPos(pos);
        saved = dust();
        OriginiumDustManager.applySimulated(level, chunk, 0);
    }

    int dust() {
        return OriginiumDustManager.getDust(level, chunk);
    }

    @Override
    public void close() {
        OriginiumDustManager.applySimulated(level, chunk, saved);
        Oridust.unmarkWritten(chunk);
    }
}
