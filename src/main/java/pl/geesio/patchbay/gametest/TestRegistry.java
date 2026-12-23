package pl.geesio.patchbay.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import pl.geesio.patchbay.Patchbay;
import pl.geesio.patchbay.platform.Platform;
//? if >=26.1 {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.resources.ResourceKey;
import pl.geesio.patchbay.platform.Registrar;
*///?} else {
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
//?}
//? if neoforge {
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
//?}
//? if forge {
/*import net.minecraftforge.event.RegisterGameTestsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
*///?}

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Zgłasza testy grze. Każda wersja robi to inaczej, więc same testy mają własną adnotację {@link ModTest}. */
public final class TestRegistry {
    private TestRegistry() {}

    private record Test(String name, int ticks, Consumer<GameTestHelper> body) {}

    private static final List<Class<?>> CLASSES = new ArrayList<>(List.of(
            LinkTests.class, RuleTests.class, MenuTests.class, MonitorTests.class, MonitorWallTests.class, ResourceTests.class));

    public static void add(Class<?> tests) {
        CLASSES.add(tests);
    }

    private static List<Test> tests() {
        return CLASSES.stream().flatMap(type -> Stream.of(type.getDeclaredMethods())
                        .filter(method -> method.isAnnotationPresent(ModTest.class))
                        .sorted(Comparator.comparing(Method::getName))
                        .map(method -> new Test((type.getSimpleName() + "/" + method.getName()).toLowerCase(Locale.ROOT),
                                method.getAnnotation(ModTest.class).timeoutTicks(), helper -> run(method, helper))))
                .toList();
    }

    private static void run(Method method, GameTestHelper helper) {
        try {
            method.invoke(null, helper);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException failure) {
                throw failure;
            }
            throw new IllegalStateException(method.getName(), e.getCause());
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(method.getName(), e);
        }
    }

    public static void init() {
        //? if >=26.1 {
        /*if (Platform.isDevelopment()) {
            tests().forEach(test -> Registrar.register(Registries.TEST_FUNCTION, test.name(), key -> test.body()));
        }
        *///?}
    }

    //? if !fabric {
    public static void attach(IEventBus modBus) {
        if (!Platform.isDevelopment()) {
            return;
        }
        modBus.addListener((RegisterGameTestsEvent event) -> {
            //? if >=26.1 {
            /*var environment = event.registerEnvironment(Patchbay.id("default"));
            for (Test test : tests()) {
                event.registerTest(Patchbay.id(test.name()), new FunctionGameTestInstance(
                        ResourceKey.create(Registries.TEST_FUNCTION, Patchbay.id(test.name())),
                        new TestData<>(environment, Patchbay.id("empty"), test.ticks(), 0, true)));
            }
            *///?} else {
            event.register(TestRegistry.class);
            //?}
        });
    }
    //?}

    //? if <26.1 {
    @GameTestGenerator
    public static Collection<TestFunction> generate() {
        return tests().stream().map(test -> new TestFunction("defaultBatch", test.name().replace('/', '.'),
                Patchbay.id("empty").toString(), test.ticks(), 0L, true, test.body())).toList();
    }
    //?}
}
