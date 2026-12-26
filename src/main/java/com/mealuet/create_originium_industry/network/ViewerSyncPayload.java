package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerData;
import com.mealuet.create_originium_industry.core.purest.BasinProcessSpec;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Sent before vanilla recipes on login and /reload. No JEI, EMI or client class dependencies. */
public record ViewerSyncPayload(ViewerData data) implements CustomPacketPayload {
    public static final Type<ViewerSyncPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "viewer_sync"));

    private static final int MAX_ROWS = 16_384;
    // A fixed byte per tier keeps every process within the bound in fits().
    private static final StreamCodec<ByteBuf, CoolingKind> TIER = ByteBufCodecs.BYTE.map(
            id -> switch (id) {
                case 0 -> CoolingKind.IDLE;
                case 1 -> CoolingKind.NORMAL;
                case 2 -> CoolingKind.SUPER;
                default -> throw new DecoderException("Unknown cooler stage " + id);
            },
            stage -> (byte) switch (stage) {
                case IDLE -> 0;
                case NORMAL -> 1;
                case SUPER -> 2;
            });
    private static final StreamCodec<ByteBuf, BasinProcessSpec> SPEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BasinProcessSpec::requireSieve,
            TIER, BasinProcessSpec::cooling,
            ByteBufCodecs.BOOL, BasinProcessSpec::rejectHeat,
            BasinProcessSpec::new);
    private static final StreamCodec<ByteBuf, Map<ResourceLocation, Integer>> AMOUNTS =
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT, MAX_ROWS);
    private static final StreamCodec<ByteBuf, ViewerData> DATA = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, SPEC, MAX_ROWS), ViewerData::processes,
            AMOUNTS, ViewerData::recipes,
            AMOUNTS, ViewerData::items,
            AMOUNTS, ViewerData::tags,
            ByteBufCodecs.VAR_INT, ViewerData::fuelTicks,
            ByteBufCodecs.VAR_INT, ViewerData::tankCapacity,
            ViewerData::new);
    public static final StreamCodec<ByteBuf, ViewerSyncPayload> STREAM_CODEC =
            DATA.map(ViewerSyncPayload::new, ViewerSyncPayload::data);

    @Override
    public Type<ViewerSyncPayload> type() {
        return TYPE;
    }

    public static void sync(OnDatapackSyncEvent event) {
        var recipients = event.getRelevantPlayers().filter(p -> p.connection.hasChannel(TYPE)).toList();
        if (recipients.isEmpty()) return;
        var payload = from(ViewerData.fromServer());
        recipients.forEach(player -> player.connection.send(payload));
    }

    public static ViewerSyncPayload from(ViewerData data) {
        // A datapack too large for this optional UI must not block login or leave stale pages.
        if (!fits(data)) {
            CreateOriginiumIndustry.LOGGER.warn("Recipe viewer metadata exceeds packet limits, omitting mappings");
            data = new ViewerData(Map.of(), Map.of(), Map.of(), Map.of(), data.fuelTicks(), data.tankCapacity());
        }
        return new ViewerSyncPayload(data);
    }

    private static boolean fits(ViewerData data) {
        // ResourceLocation is ASCII. Reserve 32 bytes for the six VarInts and at most
        // 8 per entry for its length prefix and the amount or two flags and a cooling id.
        int remaining = 1_048_576 - 32;
        for (var map : List.of(data.processes(), data.recipes(), data.items(), data.tags())) {
            if (map.size() > MAX_ROWS) return false;
            for (ResourceLocation id : map.keySet()) {
                int length = id.toString().length();
                remaining -= length + 8;
                if (length > 32_767 || remaining < 0) return false;
            }
        }
        return true;
    }
}
