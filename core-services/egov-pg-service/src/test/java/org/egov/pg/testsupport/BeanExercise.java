package org.egov.pg.testsupport;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public final class BeanExercise {

    private BeanExercise() {
    }

    public static void exercise(Class<?> clazz) throws Exception {
        Object instance = newInstance(clazz);
        if (instance == null) {
            return;
        }
        for (Method method : clazz.getMethods()) {
            String name = method.getName();
            if (name.startsWith("set") && method.getParameterCount() == 1 && !Modifier.isStatic(method.getModifiers())) {
                Object arg = defaultValue(method.getParameterTypes()[0]);
                if (arg != void.class) {
                    method.invoke(instance, arg);
                }
            }
        }
        for (Method method : clazz.getMethods()) {
            String name = method.getName();
            if (name.startsWith("get") && method.getParameterCount() == 0 && !Modifier.isStatic(method.getModifiers())) {
                method.invoke(instance);
            }
            if (name.startsWith("is") && method.getParameterCount() == 0 && method.getReturnType() == boolean.class) {
                method.invoke(instance);
            }
        }
        Method toString = clazz.getMethod("toString");
        toString.invoke(instance);
        if (hasEquals(clazz)) {
            Object other = newInstance(clazz);
            exerciseSetters(other, clazz);
            exerciseSetters(instance, clazz);
            Method equals = instance.getClass().getMethod("equals", Object.class);
            equals.invoke(instance, other);
            equals.invoke(instance, instance);
            equals.invoke(instance, new Object());
            equals.invoke(instance, new Object[] { null });
            for (Method method : clazz.getMethods()) {
                if (method.getName().startsWith("set") && method.getParameterCount() == 1) {
                    Object variant = newInstance(clazz);
                    exerciseSetters(variant, clazz);
                    Object arg = defaultValue(method.getParameterTypes()[0]);
                    if (arg != void.class) {
                        Object alt = alternateValue(method.getParameterTypes()[0], arg);
                        method.invoke(variant, alt);
                        equals.invoke(instance, variant);
                    }
                }
            }
            clazz.getMethod("hashCode").invoke(instance);
        }
    }

    private static void exerciseSetters(Object instance, Class<?> clazz) throws Exception {
        for (Method method : clazz.getMethods()) {
            String name = method.getName();
            if (name.startsWith("set") && method.getParameterCount() == 1) {
                Object arg = defaultValue(method.getParameterTypes()[0]);
                if (arg != void.class) {
                    method.invoke(instance, arg);
                }
            }
        }
    }

    private static boolean hasEquals(Class<?> clazz) {
        try {
            clazz.getMethod("equals", Object.class);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private static Object newInstance(Class<?> clazz) throws Exception {
        for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
            if (ctor.getParameterCount() == 0) {
                ctor.setAccessible(true);
                return ctor.newInstance();
            }
        }
        for (Constructor<?> ctor : clazz.getDeclaredConstructors()) {
            ctor.setAccessible(true);
            Class<?>[] types = ctor.getParameterTypes();
            Object[] args = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                Object val = defaultValue(types[i]);
                args[i] = val == void.class ? null : val;
            }
            return ctor.newInstance(args);
        }
        return null;
    }

    private static Object defaultValue(Class<?> type) {
        if (type == String.class) {
            return "test";
        }
        if (type == Long.class || type == long.class) {
            return 1L;
        }
        if (type == Integer.class || type == int.class) {
            return 1;
        }
        if (type == Boolean.class || type == boolean.class) {
            return true;
        }
        if (type == BigDecimal.class) {
            return BigDecimal.ONE;
        }
        if (type == Double.class || type == double.class) {
            return 1.0d;
        }
        if (type == Date.class) {
            return new Date(1L);
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            return constants.length > 0 ? constants[0] : null;
        }
        if (type.isArray()) {
            return Array.newInstance(type.getComponentType(), 0);
        }
        if (List.class.isAssignableFrom(type)) {
            return new ArrayList<>();
        }
        return void.class;
    }

    private static Object alternateValue(Class<?> type, Object current) {
        if (type == String.class) {
            return "alt";
        }
        if (type == Long.class || type == long.class) {
            return 2L;
        }
        if (type == Integer.class || type == int.class) {
            return 2;
        }
        if (type == Boolean.class || type == boolean.class) {
            return !(Boolean) current;
        }
        if (type == BigDecimal.class) {
            return new BigDecimal("2");
        }
        if (type == Double.class || type == double.class) {
            return 2.0d;
        }
        if (type == Date.class) {
            return new Date(2L);
        }
        return null;
    }
}