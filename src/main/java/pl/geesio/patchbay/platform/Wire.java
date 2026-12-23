package pl.geesio.patchbay.platform;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
//? if >=1.20.5 {
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.ComponentSerialization;
//?}

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** Zapis typów, których {@link FriendlyByteBuf} nie zna albo zapisuje różnie w różnych wersjach gry. */
public final class Wire {
    private Wire() {}

    public static <T> void writeList(FriendlyByteBuf buffer, List<T> list, BiConsumer<FriendlyByteBuf, T> writer) {
        buffer.writeVarInt(list.size());
        list.forEach(value -> writer.accept(buffer, value));
    }

    /** Limit chroni przed pakietem, który udaje ogromną listę. */
    public static <T> List<T> readList(FriendlyByteBuf buffer, int max, Function<FriendlyByteBuf, T> reader) {
        int size = buffer.readVarInt();
        if (size < 0 || size > max) {
            throw new DecoderException("Za długa lista: " + size + " > " + max);
        }
        List<T> list = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            list.add(reader.apply(buffer));
        }
        return List.copyOf(list);
    }

    public static void writeBlock(FriendlyByteBuf buffer, Block block) {
        buffer.writeVarInt(BuiltInRegistries.BLOCK.getId(block));
    }

    public static Block readBlock(FriendlyByteBuf buffer) {
        return BuiltInRegistries.BLOCK.byId(buffer.readVarInt());
    }

    public static void writeText(FriendlyByteBuf buffer, Component text) {
        //? if >=1.20.5
        ComponentSerialization.STREAM_CODEC.encode((RegistryFriendlyByteBuf) buffer, text);
        //? if <1.20.5
        /*buffer.writeComponent(text);*/
    }

    public static Component readText(FriendlyByteBuf buffer) {
        //? if >=1.20.5
        return ComponentSerialization.STREAM_CODEC.decode((RegistryFriendlyByteBuf) buffer);
        //? if <1.20.5
        /*return buffer.readComponent();*/
    }

    /** Bufor taki jak w prawdziwym połączeniu, do testów. */
    public static FriendlyByteBuf buffer(RegistryAccess registries) {
        //? if neoforge {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), registries,
                net.neoforged.neoforge.network.connection.ConnectionType.NEOFORGE);
        //?}
        //? if fabric && >=1.20.5
        /*return new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);*/
        //? if <1.20.5
        /*return new FriendlyByteBuf(Unpooled.buffer());*/
    }
}
