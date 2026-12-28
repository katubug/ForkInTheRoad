package net.shiroha233.roadweaver.terrain.opencl;

import net.minecraft.world.level.levelgen.DensityFunction;

import java.lang.reflect.Method;
import java.util.concurrent.ConcurrentHashMap;

// c2me swaps density functions for compiled ones the opencl compiler can't read.
// it keeps the original as its blending fallback, so compile that instead. reflection so c2me stays optional
final class CompiledDensityUnwrap {
    private static final String C2ME_BASE = "com.ishland.c2me.opts.dfc.common.gen.jvm.AbstractCompiledDensityFunction";
    private static final Method NONE;
    private static final ConcurrentHashMap<Class<?>, Method> FALLBACKS = new ConcurrentHashMap<>();

    static {
        try {
            NONE = Object.class.getMethod("hashCode");
        } catch (NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private CompiledDensityUnwrap() {}

    static DensityFunction unwrap(DensityFunction function) {
        // compiled ones can wrap compiled ones, don't loop forever on something weird
        for (int i = 0; i < 8 && function != null; i++) {
            Method getter = FALLBACKS.computeIfAbsent(function.getClass(), CompiledDensityUnwrap::find);
            if (getter == NONE) return function;
            Object next;
            try {
                next = getter.invoke(function);
            } catch (ReflectiveOperationException | RuntimeException e) {
                return function;
            }
            if (!(next instanceof DensityFunction df) || df == function) return function;
            function = df;
        }
        return function;
    }

    private static Method find(Class<?> type) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if (!C2ME_BASE.equals(c.getName())) continue;
            try {
                Method m = c.getDeclaredMethod("getFallback");
                m.setAccessible(true);
                return m;
            } catch (ReflectiveOperationException | RuntimeException e) {
                return NONE;
            }
        }
        return NONE;
    }
}
