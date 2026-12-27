package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.core.oridust.CrystalCoverage;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Replicate the visible stage to observers. Exact exposure and infection stay in ExposureSyncPayload. */
public record CrystalCoveragePayload(UUID player, int stage, boolean animate) implements CustomPacketPayload {
    public static final Type<CrystalCoveragePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "crystal_coverage"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CrystalCoveragePayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, CrystalCoveragePayload::player, ByteBufCodecs.VAR_INT, CrystalCoveragePayload::stage,
            ByteBufCodecs.BOOL, CrystalCoveragePayload::animate, CrystalCoveragePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CrystalCoveragePayload packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player().level().getPlayerByUUID(packet.player);
            if (player != null) CrystalCoverage.show(player, packet.stage, packet.animate);
        });
    }
}
