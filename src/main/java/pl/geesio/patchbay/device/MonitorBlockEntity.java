package pl.geesio.patchbay.device;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.probe.Source;
import pl.geesio.patchbay.registry.ModBlockEntities;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Monitor: wartości wybrane przez gracza i ostatnia treść ekranu, którą układa szafa.
 * W połączonym ekranie ma je tylko lewy górny róg; znajduje go {@link MonitorWall#controller}.
 */
public class MonitorBlockEntity extends DeviceBlockEntity {
    public static final int MAX_LINES = 16;
    private static final int LINES_PER_BLOCK = 4;

    private static final String TAG_SOURCES = "sources";
    private static final String TAG_CONTENT = "content";
    private static final String TAG_SCREEN = "screen";
    private static final String TAG_SEPARATE = "separate_sides";
    private static final Codec<List<Source>> SOURCES_CODEC = Source.CODEC.listOf(0, MAX_LINES);

    /** Puste oznacza wartości z reguł szafy. */
    private List<Source> sources = List.of();
    private MonitorContent content = MonitorContent.EMPTY;
    private ScreenPart screen = ScreenPart.SINGLE;
    private Set<Direction> separateSides = Set.of();

    public MonitorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MONITOR.get(), pos, state);
    }

    /** Ile wartości mieści cały ekran. */
    public int getCapacity() {
        return Math.min(MAX_LINES, LINES_PER_BLOCK * screen.width() * screen.height());
    }

    public ScreenPart getScreen() {
        return screen;
    }

    void setScreen(ScreenPart newScreen) {
        if (!newScreen.equals(screen)) {
            screen = newScreen;
            content = MonitorContent.EMPTY;
            setChanged();
            level.setBlock(worldPosition, MonitorBlock.joined(getBlockState(), newScreen),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            sync();
        }
    }

    /** Strony, z którymi gracz nie chciał łączyć tego monitora. */
    Set<Direction> getSeparateSides() {
        return separateSides;
    }

    void setSeparateSides(Set<Direction> sides) {
        separateSides = Set.copyOf(sides);
        setChanged();
    }

    public List<Source> getSources() {
        return sources;
    }

    public void setSources(List<Source> newSources) {
        if (newSources.size() > MAX_LINES) {
            throw new IllegalArgumentException("Za dużo wartości: " + newSources.size());
        }
        sources = List.copyOf(newSources);
        setChanged();
    }

    public MonitorContent getContent() {
        return content;
    }

    /** Wysyła treść graczom tylko wtedy, gdy się zmieniła. */
    public void setContent(MonitorContent newContent) {
        if (!newContent.equals(content)) {
            content = newContent;
            sync();
        }
    }

    @Override
    public void setCabinet(@Nullable BlockPos cabinet) {
        super.setCabinet(cabinet);
        content = MonitorContent.EMPTY;
        sync();
    }

    private void sync() {
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!sources.isEmpty()) {
            tag.put(TAG_SOURCES, SOURCES_CODEC.encodeStart(NbtOps.INSTANCE, sources).getOrThrow());
        }
        if (!screen.equals(ScreenPart.SINGLE)) {
            tag.put(TAG_SCREEN, ScreenPart.CODEC.encodeStart(NbtOps.INSTANCE, screen).getOrThrow());
        }
        if (!separateSides.isEmpty()) {
            tag.putIntArray(TAG_SEPARATE, separateSides.stream().map(Direction::get3DDataValue).sorted().toList());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sources = tag.contains(TAG_SOURCES)
                ? SOURCES_CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_SOURCES)).result().orElse(List.of()) : List.of();
        content = tag.contains(TAG_CONTENT)
                ? MonitorContent.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_CONTENT)).result().orElse(MonitorContent.EMPTY)
                : MonitorContent.EMPTY;
        screen = tag.contains(TAG_SCREEN)
                ? ScreenPart.CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_SCREEN)).result().orElse(ScreenPart.SINGLE)
                : ScreenPart.SINGLE;
        separateSides = Arrays.stream(tag.getIntArray(TAG_SEPARATE)).mapToObj(Direction::from3DDataValue)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Treść ekranu trafia tylko do klienta; po wczytaniu świata szafa ułoży ją od nowa. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.put(TAG_CONTENT, MonitorContent.CODEC.encodeStart(NbtOps.INSTANCE, content).getOrThrow());
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
