package pl.geesio.patchbay.compat.create;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.api.Metric;
import pl.geesio.patchbay.api.ProbeAdapter;
import pl.geesio.patchbay.api.ProbeContext;
import pl.geesio.patchbay.api.Reading;

import java.util.List;

/** Prędkość bloku kinetycznego i obciążenie całej jego sieci. */
final class KineticAdapter implements ProbeAdapter {
    private static final ResourceLocation ID = Patchbay.id("create");
    private static final Metric SPEED = new Metric(ID, "speed");
    private static final Metric STRESS = new Metric(ID, "stress");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public boolean supports(ProbeContext context) {
        return kinetic(context) != null;
    }

    @Override
    public List<Metric> metrics(ProbeContext context) {
        return List.of(SPEED, STRESS);
    }

    @Override
    public Reading read(ProbeContext context, Metric metric) {
        KineticBlockEntity kinetic = kinetic(context);
        if (kinetic != null && metric.equals(SPEED)) {
            // kierunek obrotu nie ma znaczenia; przeciążona sieć stoi, więc daje 0
            return new Reading.Value(Math.abs(kinetic.getSpeed()),
                    AllConfigs.server().kinetics.maxRotationSpeed.get());
        }
        if (kinetic != null && metric.equals(STRESS)) {
            return stress(kinetic);
        }
        return new Reading.Unavailable(Component.translatable("status.patchbay.unknown_metric", metric.key()));
    }

    /** Powyżej 100% pojemności sieć jest przeciążona. Bez źródła napędu nie ma sieci, czyli i obciążenia. */
    private static Reading stress(KineticBlockEntity kinetic) {
        if (!kinetic.hasNetwork()) {
            return new Reading.Value(0, 0);
        }
        KineticNetwork network = kinetic.getOrCreateNetwork();
        return new Reading.Value(network.calculateStress(), network.calculateCapacity());
    }

    @Override
    public Component name(Metric metric) {
        return Component.translatable("metric.patchbay.create." + metric.key());
    }

    @Override
    public ItemStack icon(Metric metric) {
        String item = metric.equals(STRESS) ? "stressometer" : "speedometer";
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse("create:" + item)).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    @Nullable
    private static KineticBlockEntity kinetic(ProbeContext context) {
        return context.level().getBlockEntity(context.pos()) instanceof KineticBlockEntity kinetic ? kinetic : null;
    }
}
