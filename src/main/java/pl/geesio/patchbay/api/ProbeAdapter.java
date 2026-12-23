package pl.geesio.patchbay.api;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Uczy sondy czytać maszyny danego rodzaju. Rejestracja: {@link ProbeAdapters#register} w konstruktorze moda.
 * Odczyty działają w wątku serwera i nie mogą niczego zmieniać w świecie. {@link #name}, {@link #icon}
 * i {@link #knownMetrics} służą oknu szafy na kliencie, więc nie mogą zależeć od świata.
 */
public interface ProbeAdapter {
    ResourceLocation id();

    boolean supports(ProbeContext context);

    /** Wartości, które da się teraz odczytać. Wywoływane tylko, gdy {@link #supports} zwraca true. */
    List<Metric> metrics(ProbeContext context);

    /** Wywoływane tylko, gdy {@link #supports} zwraca true. */
    Reading read(ProbeContext context, Metric metric);

    /** Nazwa wartości dla gracza. */
    default Component name(Metric metric) {
        return Component.literal(metric.key());
    }

    default ItemStack icon(Metric metric) {
        return ItemStack.EMPTY;
    }

    /**
     * Wartości, które gracz może znaleźć wyszukiwarką, nawet jeśli maszyna teraz ich nie ma,
     * np. przedmiot, którego właśnie zabrakło w skrzyni.
     */
    default List<Metric> knownMetrics() {
        return List.of();
    }
}
