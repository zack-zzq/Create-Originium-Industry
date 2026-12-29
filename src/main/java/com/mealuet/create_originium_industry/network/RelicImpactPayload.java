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
public record RelicImpactPayload(RelicArt art, Vec3 origin, Vec3 end, Beat beat) implements CustomPacketPayload {
    public enum Beat { CONTACT, LAUNCH, RETURN, COUNTER, FIZZLE }

    public RelicImpactPayload(RelicArt art, Vec3 origin, Vec3 end) {
        this(art, origin, end, Beat.CONTACT);
    }

    public static final Type<RelicImpactPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "relic_impact"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RelicImpactPayload> STREAM_CODEC =
            StreamCodec.ofMember(RelicImpactPayload::write, buf ->
                    new RelicImpactPayload(buf.readEnum(RelicArt.class), buf.readVec3(), buf.readVec3(), buf.readEnum(Beat.class)));

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeEnum(art);
        buf.writeVec3(origin);
        buf.writeVec3(end);
        buf.writeEnum(beat);
    }

    public static void send(Player player, RelicArt art, Vec3 origin, Vec3 end) {
        send(player, art, origin, end, Beat.CONTACT);
    }

    public static void send(Player player, RelicArt art, Vec3 origin, Vec3 end, Beat beat) {
        if (player instanceof ServerPlayer server && !player.isSpectator())
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(server, new RelicImpactPayload(art, origin, end, beat));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(RelicImpactPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> RelicEffects.add(context.player().level(), packet));
    }
}
