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
        exerciseSetters(instance, clazz);
        exerciseGetters(instance, clazz);
        Method toString = clazz.getMethod("toString");
        toString.invoke(instance);
        exerciseEqualsAndHashCode(instance, clazz);
        exerciseCollectionAddMethods(clazz);
    }

    private static void exerciseCollectionAddMethods(Class<?> clazz) throws Exception {
        Object instance = newInstance(clazz);
        if (instance == null) {
            return;
        }
        for (Method method : clazz.getMethods()) {
            if (method.getDeclaringClass() == Object.class || method.getParameterCount() != 1) {
                continue;
            }
            String name = method.getName();
            if (!name.startsWith("add") || name.contains("Callback")) {
                continue;
            }
            Class<?> paramType = method.getParameterTypes()[0];
            Object argument = BeanExerciseNewInstance.create(paramType);
            if (argument == null && !paramType.isPrimitive()) {
                continue;
            }
            method.invoke(instance, argument);
            method.invoke(instance, argument);
        }
    }

    private static void exerciseEqualsAndHashCode(Object instance, Class<?> clazz) throws Exception {
        if (!hasEquals(clazz)) {
            return;
        }
        Method equals = instance.getClass().getMethod("equals", Object.class);
        Object twin = copyViaGetters(instance, clazz);

        equals.invoke(instance, twin);
        equals.invoke(instance, instance);
        equals.invoke(instance, new Object[] { null });
        equals.invoke(instance, new Object());

        Object allNull = newInstance(clazz);
        if (allNull != null) {
            for (Method setter : setterMethods(clazz)) {
                if (!setter.getParameterTypes()[0].isPrimitive()) {
                    setter.invoke(allNull, new Object[] { null });
                }
            }
            equals.invoke(instance, allNull);
            equals.invoke(allNull, instance);
        }

        for (Method setter : setterMethods(clazz)) {
            Class<?> paramType = setter.getParameterTypes()[0];
            Object current = readProperty(instance, setter.getName().substring(3), clazz);
            Object alt = alternateValue(paramType, current);
            if (alt != SKIP) {
                Object diff = copyViaGetters(instance, clazz);
                setter.invoke(diff, alt);
                equals.invoke(instance, diff);
                equals.invoke(diff, instance);
            }
            if (!paramType.isPrimitive()) {
                Object withNull = copyViaGetters(instance, clazz);
                setter.invoke(withNull, new Object[] { null });
                equals.invoke(instance, withNull);
                equals.invoke(withNull, instance);
                boolean bothNull = current == null;
                if (!bothNull) {
                    Object onlyLeftNull = copyViaGetters(instance, clazz);
                    setter.invoke(onlyLeftNull, new Object[] { null });
                    equals.invoke(instance, onlyLeftNull);
                }
            }
        }
        clazz.getMethod("hashCode").invoke(instance);
        clazz.getMethod("hashCode").invoke(twin);
        try {
            Method canEqual = clazz.getMethod("canEqual", Object.class);
            canEqual.invoke(instance, twin);
            canEqual.invoke(instance, new Object());
        } catch (NoSuchMethodException ignored) {
            // lombok @Data on non-class types may not expose canEqual
        }
    }

    private static Object copyViaGetters(Object source, Class<?> clazz) throws Exception {
        Object copy = newInstance(clazz);
        if (copy == null) {
            return null;
        }
        for (Method getter : getterMethods(clazz)) {
            String prop = propertyName(getter);
            Method setter = findSetter(clazz, prop, getter.getReturnType());
            if (setter != null) {
                setter.invoke(copy, getter.invoke(source));
            }
        }
        return copy;
    }

    private static void exerciseSetters(Object instance, Class<?> clazz) throws Exception {
        for (Method method : setterMethods(clazz)) {
            Object arg = defaultValue(method.getParameterTypes()[0]);
            if (arg != SKIP) {
                method.invoke(instance, arg);
            }
        }
    }

    private static void exerciseGetters(Object instance, Class<?> clazz) throws Exception {
        for (Method method : getterMethods(clazz)) {
            method.invoke(instance);
        }
    }

    private static Object readProperty(Object instance, String property, Class<?> clazz) throws Exception {
        Method getter = findGetter(clazz, property);
        return getter != null ? getter.invoke(instance) : null;
    }

    private static List<Method> setterMethods(Class<?> clazz) {
        List<Method> setters = new ArrayList<>();
        for (Method method : clazz.getMethods()) {
            String name = method.getName();
            if (name.startsWith("set") && method.getParameterCount() == 1 && !Modifier.isStatic(method.getModifiers())) {
                setters.add(method);
            }
        }
        return setters;
    }

    private static List<Method> getterMethods(Class<?> clazz) {
        List<Method> getters = new ArrayList<>();
        for (Method method : clazz.getMethods()) {
            String name = method.getName();
            if (method.getParameterCount() != 0 || Modifier.isStatic(method.getModifiers())) {
                continue;
            }
            if (name.startsWith("get") && !name.equals("getClass")) {
                getters.add(method);
            } else if (name.startsWith("is") && method.getReturnType() == boolean.class) {
                getters.add(method);
            }
        }
        return getters;
    }

    private static Method findSetter(Class<?> clazz, String property, Class<?> type) {
        String setterName = "set" + property;
        for (Method method : clazz.getMethods()) {
            if (method.getName().equals(setterName) && method.getParameterCount() == 1) {
                return method;
            }
        }
        String booleanSetter = "set" + Character.toLowerCase(property.charAt(0)) + property.substring(1);
        for (Method method : clazz.getMethods()) {
            if (method.getName().equalsIgnoreCase(booleanSetter) && method.getParameterCount() == 1) {
                return method;
            }
        }
        return null;
    }

    private static Method findGetter(Class<?> clazz, String property) {
        String getName = "get" + property;
        String isName = "is" + property;
        for (Method method : clazz.getMethods()) {
            if ((method.getName().equals(getName) || method.getName().equals(isName)) && method.getParameterCount() == 0) {
                return method;
            }
        }
        return null;
    }

    private static String propertyName(Method getter) {
        String name = getter.getName();
        if (name.startsWith("get")) {
            return name.substring(3);
        }
        return name.substring(2);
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
                args[i] = val == SKIP ? null : val;
            }
            return ctor.newInstance(args);
        }
        return null;
    }

    private static final Object SKIP = new Object();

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
        if (type == Float.class || type == float.class) {
            return 1.0f;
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
        return SKIP;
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
        if (type == Float.class || type == float.class) {
            return 2.0f;
        }
        if (type == Date.class) {
            return new Date(2L);
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            if (constants.length > 1) {
                return constants[1];
            }
            return constants.length > 0 ? constants[0] : null;
        }
        return SKIP;
    }
}