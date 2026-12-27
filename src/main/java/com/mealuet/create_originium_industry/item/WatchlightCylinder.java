package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIDataComponents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** The first chambers contain spent cases, followed by live rounds, then empty bores. */
public record WatchlightCylinder(int loaded, int spent) {
    public static final int CAPACITY = 6;
    public static final WatchlightCylinder EMPTY = new WatchlightCylinder(0, 0);
    private static final Codec<Integer> COUNT = Codec.intRange(0, CAPACITY);
    public static final Codec<WatchlightCylinder> CODEC = RecordCodecBuilder.<WatchlightCylinder>create(instance ->
            instance.group(COUNT.fieldOf("loaded").forGetter(WatchlightCylinder::loaded),
                    COUNT.fieldOf("spent").forGetter(WatchlightCylinder::spent)).apply(instance, WatchlightCylinder::new))
            .validate(value -> value.spent <= value.loaded ? DataResult.success(value)
                    : DataResult.error(() -> "Spent cases exceed the cylinder load"));
    public static final StreamCodec<ByteBuf, WatchlightCylinder> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public static WatchlightCylinder of(ItemStack stack) {
        return stack.getOrDefault(COIDataComponents.WATCHLIGHT_CYLINDER.get(), EMPTY);
    }

    public void store(ItemStack stack) {
        stack.set(COIDataComponents.WATCHLIGHT_CYLINDER.get(), this);
    }

    public int remaining() {
        return loaded - spent;
    }

    public boolean empty() {
        return remaining() == 0;
    }

    public WatchlightCylinder fire() {
        if (empty()) throw new IllegalStateException("Empty cylinder");
        return new WatchlightCylinder(loaded, spent + 1);
    }
}
