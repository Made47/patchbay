package pl.geesio.patchbay.device;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.link.Links;
import pl.geesio.patchbay.probe.Source;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Łączenie sąsiednich monitorów w jeden ekran. Ekran zawsze jest pełnym prostokątem, a dla szafy jednym urządzeniem.
 * Tylko serwer.
 */
public final class MonitorWall {
    private MonitorWall() {}

    /** Prostokąt względem wybranego monitora: kolumny w prawo, rzędy w dół. */
    private record Rect(int left, int top, int right, int bottom) {
        int area() {
            return (right - left + 1) * (bottom - top + 1);
        }

        boolean contains(int column, int row) {
            return column >= left && column <= right && row >= top && row <= bottom;
        }
    }

    /** Monitor sterujący ekranem, do którego należy podana pozycja; null, gdy nie ma tam monitora. */
    @Nullable
    public static MonitorBlockEntity controller(Level level, BlockPos pos) {
        MonitorBlockEntity monitor = monitor(level, pos);
        if (monitor == null || monitor.getScreen().isCorner()) {
            return monitor;
        }
        ScreenPart part = monitor.getScreen();
        BlockPos cornerPos = part.corner(pos, facing(monitor));
        if (!level.isLoaded(cornerPos)) {
            return null;
        }
        MonitorBlockEntity corner = monitor(level, cornerPos);
        if (corner != null && facing(corner) == facing(monitor)
                && corner.getScreen().equals(new ScreenPart(0, 0, part.width(), part.height()))) {
            return corner;
        }
        monitor.setScreen(ScreenPart.SINGLE); // ekran rozerwany z zewnątrz, np. przez kopiowanie struktur
        return monitor;
    }

    /** Dołącza nowo postawiony monitor do sąsiadów. Osobny zapamiętuje, z którymi stronami ma się nie łączyć. */
    public static void place(Level level, BlockPos pos, boolean separate) {
        MonitorBlockEntity placed = monitor(level, pos);
        if (placed == null) {
            return;
        }
        if (separate) {
            Direction facing = facing(placed);
            Set<Direction> sides = new HashSet<>();
            for (Direction side : Direction.values()) {
                if (side.getAxis() != facing.getAxis() && monitor(level, pos.relative(side)) != null) {
                    sides.add(side);
                }
            }
            placed.setSeparateSides(sides);
            return;
        }
        Rect rect = largest(level, placed, any -> true);
        if (rect.area() > 1) {
            merge(level, placed, rect);
        }
    }

    /** Dzieli ekran, z którego znika monitor. Szafę i wartości zachowuje największa z pozostałych części. */
    public static void remove(Level level, BlockPos pos, BlockState oldState) {
        if (!(level.getBlockEntity(pos) instanceof MonitorBlockEntity removed)) {
            return;
        }
        ScreenPart part = removed.getScreen();
        if (part.width() * part.height() == 1) {
            return;
        }
        Direction facing = oldState.getValue(DeviceBlock.FACING);
        BlockPos cornerPos = part.corner(pos, facing);
        MonitorBlockEntity corner = level.isLoaded(cornerPos)
                && level.getBlockEntity(cornerPos) instanceof MonitorBlockEntity be ? be : null;
        List<MonitorBlockEntity> rest = new ArrayList<>();
        for (int row = 0; row < part.height(); row++) {
            for (int column = 0; column < part.width(); column++) {
                MonitorBlockEntity monitor = monitor(level, ScreenPart.offset(cornerPos, facing, column, row));
                if (monitor != null && monitor != removed && facing(monitor) == facing
                        && monitor.getScreen().equals(new ScreenPart(column, row, part.width(), part.height()))) {
                    rest.add(monitor);
                }
            }
        }
        rest.forEach(monitor -> monitor.setScreen(ScreenPart.SINGLE));

        MonitorBlockEntity heir = null;
        int heirArea = 0;
        for (MonitorBlockEntity monitor : rest) {
            if (monitor.getScreen().equals(ScreenPart.SINGLE)) {
                Rect rect = largest(level, monitor, rest::contains);
                MonitorBlockEntity piece = arrange(level, monitor, rect);
                if (rect.area() > heirArea) {
                    heir = piece;
                    heirArea = rect.area();
                }
            }
        }
        if (heir != null && corner != null && heir != corner) {
            heir.setSources(corner.getSources());
            corner.setSources(List.of());
            Links.move(level, corner, heir);
        }
    }

    /**
     * Największy prostokąt z tym monitorem, złożony z całych ekranów. Nie łączy ekranów różnych szaf ani stron,
     * które gracz rozdzielił, i nie rusza ekranu, którego szafa jest niezaładowana, bo nie dałoby się jej powiadomić.
     */
    private static Rect largest(Level level, MonitorBlockEntity start, Predicate<MonitorBlockEntity> allowed) {
        Direction facing = facing(start);
        Map<BlockPos, MonitorBlockEntity> cells = new HashMap<>();
        for (int row = 1 - ScreenPart.MAX_HEIGHT; row < ScreenPart.MAX_HEIGHT; row++) {
            for (int column = 1 - ScreenPart.MAX_WIDTH; column < ScreenPart.MAX_WIDTH; column++) {
                MonitorBlockEntity monitor = monitor(level, ScreenPart.offset(start.getBlockPos(), facing, column, row));
                if (monitor != null && facing(monitor) == facing && allowed.test(monitor)) {
                    cells.put(monitor.getBlockPos(), monitor);
                }
            }
        }
        Rect best = new Rect(0, 0, 0, 0);
        for (int left = 1 - ScreenPart.MAX_WIDTH; left <= 0; left++) {
            for (int right = 0; right < left + ScreenPart.MAX_WIDTH; right++) {
                for (int top = 1 - ScreenPart.MAX_HEIGHT; top <= 0; top++) {
                    for (int bottom = 0; bottom < top + ScreenPart.MAX_HEIGHT; bottom++) {
                        Rect rect = new Rect(left, top, right, bottom);
                        if (rect.area() > best.area() && fits(level, start.getBlockPos(), facing, cells, rect)) {
                            best = rect;
                        }
                    }
                }
            }
        }
        return best;
    }

    private static boolean fits(Level level, BlockPos start, Direction facing, Map<BlockPos, MonitorBlockEntity> cells, Rect rect) {
        BlockPos cabinet = null;
        for (int row = rect.top(); row <= rect.bottom(); row++) {
            for (int column = rect.left(); column <= rect.right(); column++) {
                BlockPos pos = ScreenPart.offset(start, facing, column, row);
                MonitorBlockEntity monitor = cells.get(pos);
                if (monitor == null) {
                    return false;
                }
                ScreenPart part = monitor.getScreen();
                int left = column - part.column();
                int top = row - part.row();
                if (!rect.contains(left, top) || !rect.contains(left + part.width() - 1, top + part.height() - 1)) {
                    return false;
                }
                Direction right = ScreenPart.right(facing);
                Direction up = ScreenPart.top(facing);
                Set<Direction> separate = monitor.getSeparateSides();
                if (separate.contains(right) && column < rect.right() || separate.contains(right.getOpposite()) && column > rect.left()
                        || separate.contains(up) && row > rect.top() || separate.contains(up.getOpposite()) && row < rect.bottom()) {
                    return false;
                }
                BlockPos linked = monitor.getCabinet();
                if (linked != null) {
                    if (cabinet != null && !cabinet.equals(linked) || !level.isLoaded(linked)) {
                        return false;
                    }
                    cabinet = linked;
                }
            }
        }
        return true;
    }

    /** Łączy prostokąt i zbiera w rogu połączenie z szafą oraz wartości wszystkich dawnych ekranów. */
    private static void merge(Level level, MonitorBlockEntity start, Rect rect) {
        List<MonitorBlockEntity> parts = parts(level, start, rect);
        Set<Source> sources = new LinkedHashSet<>();
        // odłączony monitor może pamiętać wartości z zupełnie innej szafy
        boolean linked = parts.stream().anyMatch(monitor -> monitor.getCabinet() != null);
        parts.stream().filter(monitor -> !linked || monitor.getCabinet() != null)
                .forEach(monitor -> sources.addAll(monitor.getSources()));
        MonitorBlockEntity corner = arrange(level, start, rect);
        for (MonitorBlockEntity monitor : parts) {
            if (monitor != corner) {
                monitor.setSources(List.of());
                if (corner.getCabinet() == null) {
                    Links.move(level, monitor, corner);
                } else {
                    Links.unlinkDevice(level, monitor.getBlockPos());
                }
            }
        }
        corner.setSources(sources.stream().limit(MonitorBlockEntity.MAX_LINES).toList());
    }

    /** Ustawia monitorom miejsca w ekranie i zwraca jego róg. */
    private static MonitorBlockEntity arrange(Level level, MonitorBlockEntity start, Rect rect) {
        List<MonitorBlockEntity> parts = parts(level, start, rect);
        int width = rect.right() - rect.left() + 1;
        int height = rect.bottom() - rect.top() + 1;
        for (int i = 0; i < parts.size(); i++) {
            parts.get(i).setScreen(new ScreenPart(i % width, i / width, width, height));
        }
        return parts.getFirst();
    }

    /** Monitory prostokąta, rzędami od lewego górnego rogu. */
    private static List<MonitorBlockEntity> parts(Level level, MonitorBlockEntity start, Rect rect) {
        List<MonitorBlockEntity> parts = new ArrayList<>(rect.area());
        for (int row = rect.top(); row <= rect.bottom(); row++) {
            for (int column = rect.left(); column <= rect.right(); column++) {
                parts.add(monitor(level, ScreenPart.offset(start.getBlockPos(), facing(start), column, row)));
            }
        }
        return parts;
    }

    /** Sprawdza też blok, bo przy rozbijaniu blok znika przed swoim BlockEntity. */
    @Nullable
    private static MonitorBlockEntity monitor(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof MonitorBlock
                && level.getBlockEntity(pos) instanceof MonitorBlockEntity monitor ? monitor : null;
    }

    private static Direction facing(MonitorBlockEntity monitor) {
        return monitor.getBlockState().getValue(DeviceBlock.FACING);
    }
}
