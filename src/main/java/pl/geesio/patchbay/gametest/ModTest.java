package pl.geesio.patchbay.gametest;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Test w grze: statyczna metoda z jednym parametrem GameTestHelper, w klasie dodanej do {@link TestRegistry}. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ModTest {
    int timeoutTicks() default 100;
}
