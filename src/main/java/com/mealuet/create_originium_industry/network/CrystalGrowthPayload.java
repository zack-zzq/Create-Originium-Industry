package com.mealuet.create_originium_industry.network;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.core.oridust.internal.MobCrystallization;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Monster;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

/** A tracking snapshot. Clients advance the visual clock between corrections. */
public record CrystalGrowthPayload(int id, UUID uuid, int ticks) implements CustomPacketPayload {
    public static final Type<CrystalGrowthPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "crystal_growth"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CrystalGrowthPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CrystalGrowthPayload::id, UUIDUtil.STREAM_CODEC, CrystalGrowthPayload::uuid,
            ByteBufCodecs.VAR_INT, CrystalGrowthPayload::ticks, CrystalGrowthPayload::new);

    public CrystalGrowthPayload(Monster mob, int ticks) {
        this(mob.getId(), mob.getUUID(), ticks);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CrystalGrowthPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = context.player().level();
            if (level.getEntity(packet.id) instanceof Monster mob && mob.getUUID().equals(packet.uuid)) {
                MobCrystallization.setClock(mob, packet.ticks);
            }
        });
    }
}
