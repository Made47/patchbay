package pl.geesio.patchbay.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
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

    public static Metric read(FriendlyByteBuf buffer) {
        return new Metric(buffer.readResourceLocation(), buffer.readUtf());
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeResourceLocation(adapter);
        buffer.writeUtf(key);
    }
}
