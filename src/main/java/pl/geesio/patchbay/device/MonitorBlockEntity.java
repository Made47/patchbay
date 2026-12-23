package pl.geesio.patchbay.device;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.probe.Source;
import pl.geesio.patchbay.registry.ModBlockEntities;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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
    private static final Codec<List<Source>> SOURCES_CODEC = Source.CODEC.listOf();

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

    /** Miejsce zajęte przez ekran, którego rogiem jest ten monitor. */
    public AABB getScreenBox() {
        BlockPos end = ScreenPart.offset(worldPosition, getBlockState().getValue(DeviceBlock.FACING),
                screen.width() - 1, screen.height() - 1);
        return new AABB(worldPosition).minmax(new AABB(end));
    }

    //? if forge {
    /*@Override
    public AABB getRenderBoundingBox() {
        return getScreenBox();
    }
    *///?}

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
    public void onBroken(Level level, BlockPos pos, BlockState state) {
        MonitorWall.remove(level, pos, state);
        super.onBroken(level, pos, state);
    }

    /** Treść ekranu trafia tylko do klienta; po wczytaniu świata szafa ułoży ją od nowa. */
    @Override
    protected void save(Writer data, boolean forClient) {
        super.save(data, forClient);
        if (!sources.isEmpty()) {
            data.put(TAG_SOURCES, SOURCES_CODEC, sources);
        }
        if (!screen.equals(ScreenPart.SINGLE)) {
            data.put(TAG_SCREEN, ScreenPart.CODEC, screen);
        }
        if (!separateSides.isEmpty()) {
            data.put(TAG_SEPARATE, Codec.INT_STREAM, separateSides.stream().mapToInt(Direction::get3DDataValue).sorted());
        }
        if (forClient) {
            data.put(TAG_CONTENT, MonitorContent.CODEC, content);
        }
    }

    @Override
    protected void load(Reader data) {
        super.load(data);
        sources = data.get(TAG_SOURCES, SOURCES_CODEC).map(list -> List.copyOf(list.subList(0, Math.min(MAX_LINES, list.size()))))
                .orElse(List.of());
        content = data.get(TAG_CONTENT, MonitorContent.CODEC).orElse(MonitorContent.EMPTY);
        screen = data.get(TAG_SCREEN, ScreenPart.CODEC).orElse(ScreenPart.SINGLE);
        separateSides = data.get(TAG_SEPARATE, Codec.INT_STREAM).orElse(IntStream.empty()).mapToObj(Direction::from3DDataValue)
                .collect(Collectors.toUnmodifiableSet());
    }
}
