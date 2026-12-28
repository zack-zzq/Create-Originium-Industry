package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.client.RelicEffects;
import com.mealuet.create_originium_industry.item.RelicArt;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Send the clipped world-space endpoints once, including on a clean miss. */
public record RelicImpactPayload(RelicArt art, Vec3 origin, Vec3 end) implements CustomPacketPayload {
    public static final Type<RelicImpactPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "relic_impact"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RelicImpactPayload> STREAM_CODEC =
            StreamCodec.ofMember(RelicImpactPayload::write, buf ->
                    new RelicImpactPayload(buf.readEnum(RelicArt.class), buf.readVec3(), buf.readVec3()));

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeEnum(art);
        buf.writeVec3(origin);
        buf.writeVec3(end);
    }

    public static void send(Player player, RelicArt art, Vec3 origin, Vec3 end) {
        if (player instanceof ServerPlayer server && !player.isSpectator())
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(server, new RelicImpactPayload(art, origin, end));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RelicImpactPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> RelicEffects.add(context.player().level(), packet));
    }
}
