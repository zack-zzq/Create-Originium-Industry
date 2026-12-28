package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.RelicArt;
import com.mealuet.create_originium_industry.item.RelicCast;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** Only a server can start a stroke. Elapsed time lets late observers join in progress. */
public record RelicCastPayload(int id, UUID uuid, RelicArt art, int elapsed) implements CustomPacketPayload {
    public static final Type<RelicCastPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "relic_cast"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RelicCastPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RelicCastPayload::id, UUIDUtil.STREAM_CODEC, RelicCastPayload::uuid,
            ByteBufCodecs.idMapper(i -> RelicArt.values()[i], RelicArt::ordinal), RelicCastPayload::art,
            ByteBufCodecs.VAR_INT, RelicCastPayload::elapsed, RelicCastPayload::new);

    public RelicCastPayload(Player player, RelicArt art, int elapsed) {
        this(player.getId(), player.getUUID(), art, elapsed);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RelicCastPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().level().getEntity(packet.id) instanceof Player player
                    && player.getUUID().equals(packet.uuid)) RelicCast.observe(player, packet.art, packet.elapsed);
        });
    }
}
