package pl.geesio.patchbay.probe;

import pl.geesio.patchbay.api.Reading;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/** Odczyty jednego przebiegu szafy: ta sama wartość potrzebna kilku regułom i monitorom jest czytana raz. */
public final class Readings {
    private final Function<Source, Reading> reader;
    private final Map<Source, Reading> cache = new HashMap<>();

    public Readings(Function<Source, Reading> reader) {
        this.reader = reader;
    }

    public Reading get(Source source) {
        return cache.computeIfAbsent(source, reader);
    }
}
