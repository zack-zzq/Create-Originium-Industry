package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.compat.recipeviewer.ClientViewerData;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * World state, weapon controls and optional recipe viewer metadata.
 */
public final class COINetwork {

    private COINetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(DustSyncPayload.TYPE, DustSyncPayload.STREAM_CODEC, DustSyncPayload::handle);
        registrar.playToClient(CrystalCoveragePayload.TYPE, CrystalCoveragePayload.STREAM_CODEC, CrystalCoveragePayload::handle);
        registrar.playToClient(CrystalGrowthPayload.TYPE, CrystalGrowthPayload.STREAM_CODEC, CrystalGrowthPayload::handle);
        registrar.playToClient(ExposureSyncPayload.TYPE, ExposureSyncPayload.STREAM_CODEC, ExposureSyncPayload::handle);
        registrar.versioned("3").playToClient(RelicImpactPayload.TYPE, RelicImpactPayload.STREAM_CODEC, RelicImpactPayload::handle);
        registrar.versioned("3").playToClient(RelicCastPayload.TYPE, RelicCastPayload.STREAM_CODEC,
                RelicCastPayload::handle);
        registrar.versioned("2").playToServer(WatchlightInputPayload.TYPE, WatchlightInputPayload.STREAM_CODEC,
                WatchlightInputPayload::handle);
        registrar.versioned("3").playToClient(WatchlightCyclePayload.TYPE, WatchlightCyclePayload.STREAM_CODEC,
                WatchlightCyclePayload::handle);
        registrar.optional().versioned("2").playToClient(ViewerSyncPayload.TYPE, ViewerSyncPayload.STREAM_CODEC,
                (payload, context) -> ClientViewerData.replace(payload.data()));
    }
}
