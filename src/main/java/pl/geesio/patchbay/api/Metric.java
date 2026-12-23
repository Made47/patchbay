package pl.geesio.patchbay.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * Co odczytać: adapter i jego własny klucz, np. {@code patchbay:items} + {@code minecraft:iron_ingot}.
 * Zapisuje się w świecie, więc klucze muszą pozostać stałe między wersjami adaptera.
 */
public record Metric(ResourceLocation adapter, String key) {
    public static final Codec<Metric> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("adapter").forGetter(Metric::adapter),
            Codec.STRING.fieldOf("key").forGetter(Metric::key)
    ).apply(i, Metric::new));

    public static final StreamCodec<ByteBuf, Metric> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, Metric::adapter,
            ByteBufCodecs.STRING_UTF8, Metric::key,
            Metric::new);
}
