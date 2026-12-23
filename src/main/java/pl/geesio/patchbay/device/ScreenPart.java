package pl.geesio.patchbay.device;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Miejsce monitora w połączonym ekranie, licząc od lewego górnego rogu.
 * Sam róg (0, 0) steruje ekranem: ma szafę, wybrane wartości i treść.
 */
public record ScreenPart(int column, int row, int width, int height) {
    public static final int MAX_WIDTH = 8;
    public static final int MAX_HEIGHT = 6;
    public static final ScreenPart SINGLE = new ScreenPart(0, 0, 1, 1);

    public static final Codec<ScreenPart> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, MAX_WIDTH - 1).fieldOf("column").forGetter(ScreenPart::column),
            Codec.intRange(0, MAX_HEIGHT - 1).fieldOf("row").forGetter(ScreenPart::row),
            Codec.intRange(1, MAX_WIDTH).fieldOf("width").forGetter(ScreenPart::width),
            Codec.intRange(1, MAX_HEIGHT).fieldOf("height").forGetter(ScreenPart::height)
    ).apply(i, ScreenPart::new));

    public boolean isCorner() {
        return column == 0 && row == 0;
    }

    /** Pozycja lewego górnego rogu ekranu, którego częścią jest monitor na {@code pos}. */
    public BlockPos corner(BlockPos pos, Direction facing) {
        return offset(pos, facing, -column, -row);
    }

    /** Prawa strona ekranu z punktu widzenia patrzącego. Tak samo układa treść MonitorRenderer. */
    public static Direction right(Direction facing) {
        return facing.getAxis().isVertical() ? Direction.EAST : facing.getCounterClockWise();
    }

    public static Direction top(Direction facing) {
        return switch (facing) {
            case UP -> Direction.NORTH;
            case DOWN -> Direction.SOUTH;
            default -> Direction.UP;
        };
    }

    /** Przesuwa pozycję o tyle kolumn w prawo i rzędów w dół. */
    public static BlockPos offset(BlockPos pos, Direction facing, int columns, int rows) {
        return pos.relative(right(facing), columns).relative(top(facing), -rows);
    }
}
