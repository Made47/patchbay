package pl.geesio.patchbay.platform;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
//? if >=26.1 {
/*import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
*///?} else {
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
//?}
//? if >=26.4 {
/*import net.minecraft.core.HolderGetter;
*///?} elif >=1.20.5 {
import net.minecraft.core.HolderLookup;
//?}

import java.util.Optional;

/** Dane bloku zapisywane przez kodeki, niezależnie od tego, jak zapisuje je dana wersja gry. */
public abstract class SavedBlockEntity extends BlockEntity {
    private boolean savingForClient;

    protected SavedBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** @param forClient zapis nie trafia na dysk, tylko do gracza, który widzi blok */
    protected abstract void save(Writer data, boolean forClient);

    protected abstract void load(Reader data);

    /** Blok znika ze świata, ale ten obiekt jest jeszcze na swoim miejscu. */
    public void onBroken(Level level, BlockPos pos, BlockState state) {}

    //? if >=26.1 {
    /*public record Writer(ValueOutput data) {
        public <T> void put(String key, Codec<T> codec, T value) {
            data.store(key, codec, value);
        }
    }

    public record Reader(ValueInput data) {
        /^* Puste także wtedy, gdy zapis jest uszkodzony. ^/
        public <T> Optional<T> get(String key, Codec<T> codec) {
            return data.read(key, codec);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        save(new Writer(output), savingForClient);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        load(new Reader(input));
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        onBroken(level, pos, state);
    }
    *///?} else {
    public record Writer(CompoundTag data) {
        public <T> void put(String key, Codec<T> codec, T value) {
            codec.encodeStart(NbtOps.INSTANCE, value).result().ifPresent(tag -> data.put(key, tag));
        }
    }

    public record Reader(CompoundTag data) {
        /** Puste także wtedy, gdy zapis jest uszkodzony. */
        public <T> Optional<T> get(String key, Codec<T> codec) {
            Tag tag = data.get(key);
            return tag == null ? Optional.empty() : codec.parse(NbtOps.INSTANCE, tag).result();
        }
    }
    //?}

    //? if >=1.20.5 <26.1 {
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        save(new Writer(tag), savingForClient);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        load(new Reader(tag));
    }
    //?}

    //? if <1.20.5 {
    /*@Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        save(new Writer(tag), savingForClient);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        load(new Reader(tag));
    }
    *///?}

    @Override
    public CompoundTag getUpdateTag(/*? if >=26.4 {*//*HolderGetter.Provider registries*//*?} elif >=1.20.5 {*/HolderLookup.Provider registries/*?}*/) {
        savingForClient = true;
        try {
            return saveWithoutMetadata(/*? if >=1.20.5 {*/registries/*?}*/);
        } finally {
            savingForClient = false;
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
