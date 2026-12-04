package me.thanhtnt2.nrcompat.core.guard;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

public final class Reflect {
    private Reflect() {}

    private static Class<?> load(String name) throws ClassNotFoundException {
        ClassLoader[] loaders = {Reflect.class.getClassLoader(), Thread.currentThread().getContextClassLoader(), ClassLoader.getSystemClassLoader()};
        ClassNotFoundException last = null;
        for (ClassLoader loader : loaders) {
            if (loader == null) continue;
            try {
                return Class.forName(name, false, loader);
            } catch (ClassNotFoundException e) {
                last = e;
            }
        }
        throw last != null ? last : new ClassNotFoundException(name);
    }

    public static Class<?> cls(String name) {
        try {
            return load(name);
        } catch (ClassNotFoundException | LinkageError e) {
            throw new ApiMismatchException("class not found: " + name);
        }
    }

    public static boolean exists(String name) {
        try {
            load(name);
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    public static Method method(Class<?> owner, String name, Class<?>... params) {
        try {
            return owner.getMethod(name, params);
        } catch (NoSuchMethodException ignored) {
            // fall through to declared (protected/private) lookup
        }
        try {
            Method m = owner.getDeclaredMethod(name, params);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException | RuntimeException e) {
            throw new ApiMismatchException("method not found: " + owner.getName() + "#" + name);
        }
    }

    public static Field field(Class<?> owner, String name) {
        try {
            Field f = owner.getField(name);
            return f;
        } catch (NoSuchFieldException ignored) {
            // fall through to declared (private) lookup
        }
        try {
            Field f = owner.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException | RuntimeException e) {
            throw new ApiMismatchException("field not found: " + owner.getName() + "#" + name);
        }
    }

    public static Method staticMethod(Class<?> owner, String name, Class<?>... params) {
        Method m = method(owner, name, params);
        if (!Modifier.isStatic(m.getModifiers())) {
            throw new ApiMismatchException("method is not static: " + owner.getName() + "#" + name);
        }
        return m;
    }

    /** Finds a public static, non-final field of the given type (so it can be written at runtime). */
    public static Field writableStaticField(Class<?> owner, String name, Class<?> type) {
        try {
            Field f = owner.getField(name);
            int mod = f.getModifiers();
            if (!Modifier.isStatic(mod) || Modifier.isFinal(mod) || f.getType() != type) {
                throw new ApiMismatchException("field has a different shape: " + owner.getName() + "#" + name);
            }
            return f;
        } catch (NoSuchFieldException e) {
            throw new ApiMismatchException("field not found: " + owner.getName() + "#" + name);
        }
    }
}
