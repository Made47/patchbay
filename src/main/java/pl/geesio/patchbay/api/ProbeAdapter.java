package pl.geesio.patchbay.api;

import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Uczy sondy czytać maszyny danego rodzaju. Rejestracja: {@link ProbeAdapters#register} w konstruktorze moda.
 * Wywoływany tylko w wątku serwera i nie może niczego zmieniać w świecie.
 */
public interface ProbeAdapter {
    ResourceLocation id();

    boolean supports(ProbeContext context);

    /** Wartości, które da się teraz odczytać. Wywoływane tylko, gdy {@link #supports} zwraca true. */
    List<Metric> metrics(ProbeContext context);

    /** Wywoływane tylko, gdy {@link #supports} zwraca true. */
    Reading read(ProbeContext context, Metric metric);
}
