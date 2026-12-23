package pl.geesio.patchbay.api;

import net.minecraft.network.chat.Component;

/** Wynik odczytu: wartość albo powód, dla którego jej nie ma. */
public sealed interface Reading {
    /** @param capacity pojemność; 0, jeśli dana wartość jej nie ma (wtedy nie da się liczyć procentów) */
    record Value(double amount, double capacity) implements Reading {
        public Value {
            if (!Double.isFinite(amount) || !Double.isFinite(capacity)) {
                throw new IllegalArgumentException("Odczyt musi być skończoną liczbą: " + amount + " / " + capacity);
            }
        }
    }

    record Unavailable(Component reason) implements Reading {}
}
