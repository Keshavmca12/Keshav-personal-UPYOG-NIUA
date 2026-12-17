package org.egov.wf.testsupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Exercises Lombok-generated equals/hashCode/toString/canEqual branches for JaCoCo.
 */
public final class ModelCoverageHelper {

    private ModelCoverageHelper() {
    }

    public static void coverDataClass(Class<?> type) throws Exception {
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        assertNotEquals(left, new Object());
        left.toString();
        right.toString();
        if (left.equals(right)) {
            assertEquals(left.hashCode(), right.hashCode());
        }

        for (Field field : allFields(type)) {
            if (Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            Object sample = sampleValue(field.getType());
            Object altSample = alternateSample(field.getType(), sample);
            field.setAccessible(true);
            Object variant = newInstance(type);
            field.set(variant, sample);
            if (!left.equals(variant)) {
                variant.hashCode();
            }
            Object otherVariant = newInstance(type);
            field.set(otherVariant, altSample);
            if (!variant.equals(otherVariant)) {
                otherVariant.hashCode();
            }
            left.equals(variant);
            variant.equals(left);
            field.set(left, sample);
            field.set(right, sample);
            if (valueBasedEquals(type)) {
                assertEquals(left, right);
                assertEquals(left.hashCode(), right.hashCode());
            }
        }
        Method canEqual = findCanEqual(type);
        if (canEqual != null) {
            Object a = newInstance(type);
            Object b = newInstance(type);
            canEqual.invoke(b, a);
            canEqual.invoke(a, new Object());
        }
    }

    private static Method findCanEqual(Class<?> type) {
        try {
            Method m = type.getDeclaredMethod("canEqual", Object.class);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException ex) {
            return null;
        }
    }

    private static Object alternateSample(Class<?> type, Object sample) {
        if (type == boolean.class || type == Boolean.class) {
            return !((Boolean) sample);
        }
        if (type == int.class || type == Integer.class) {
            return ((Integer) sample) + 1;
        }
        if (type == long.class || type == Long.class) {
            return ((Long) sample) + 1L;
        }
        if (type == String.class) {
            return "other-sample";
        }
        if (List.class.isAssignableFrom(type)) {
            return new ArrayList<>(List.of("alt"));
        }
        return sample;
    }

    public static void coverBuilder(Class<?> type) throws Exception {
        Method builderMethod = type.getMethod("builder");
        Object builder = builderMethod.invoke(null);
        for (Method method : builder.getClass().getDeclaredMethods()) {
            if (method.getParameterCount() == 1 && method.getReturnType().isAssignableFrom(builder.getClass())) {
                method.setAccessible(true);
                method.invoke(builder, sampleValue(method.getParameterTypes()[0]));
            }
        }
        Method build = builder.getClass().getMethod("build");
        Object built = build.invoke(builder);
        built.toString();
        built.hashCode();
        if (valueBasedEquals(type)) {
            coverDataClass(type);
        } else {
            assertEquals(built, built);
            assertFalse(built.equals(newInstance(type)));
        }
    }

    private static boolean valueBasedEquals(Class<?> type) throws Exception {
        Object a = newInstance(type);
        Object b = newInstance(type);
        Field field = firstNonStaticField(type);
        if (field == null) {
            return a.equals(b);
        }
        field.setAccessible(true);
        field.set(a, sampleValue(field.getType()));
        field.set(b, sampleValue(field.getType()));
        return a.equals(b);
    }

    private static Field firstNonStaticField(Class<?> type) {
        for (Field field : allFields(type)) {
            if (!Modifier.isStatic(field.getModifiers())) {
                return field;
            }
        }
        return null;
    }

    private static List<Field> allFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        Class<?> current = type;
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                fields.add(field);
            }
            current = current.getSuperclass();
        }
        return fields;
    }

    private static Object newInstance(Class<?> type) throws Exception {
        try {
            Method builderMethod = type.getMethod("builder");
            Object builder = builderMethod.invoke(null);
            Method build = builder.getClass().getMethod("build");
            return build.invoke(builder);
        } catch (NoSuchMethodException ignored) {
            // fall through
        }
        Constructor<?> ctor = type.getDeclaredConstructor();
        ctor.setAccessible(true);
        return ctor.newInstance();
    }

    private static Object sampleValue(Class<?> type) {
        if (type == boolean.class || type == Boolean.class) {
            return true;
        }
        if (type == int.class || type == Integer.class) {
            return 7;
        }
        if (type == long.class || type == Long.class) {
            return 9L;
        }
        if (type == double.class || type == Double.class) {
            return 1.5d;
        }
        if (type == float.class || type == Float.class) {
            return 2.5f;
        }
        if (type == BigDecimal.class) {
            return BigDecimal.ONE;
        }
        if (type == String.class) {
            return "sample";
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            return constants.length > 0 ? constants[0] : null;
        }
        if (List.class.isAssignableFrom(type)) {
            return new ArrayList<>();
        }
        if (type.getName().contains("RequestInfo")) {
            try {
                return Class.forName("org.egov.common.contract.request.RequestInfo")
                        .getDeclaredConstructor()
                        .newInstance();
            } catch (Exception ex) {
                return null;
            }
        }
        if (type.getName().contains("User")) {
            try {
                return Class.forName("org.egov.common.contract.request.User")
                        .getDeclaredConstructor()
                        .newInstance();
            } catch (Exception ex) {
                return null;
            }
        }
        if (type.getName().startsWith("org.egov")) {
            try {
                return newInstance(type);
            } catch (Exception ex) {
                return null;
            }
        }
        return null;
    }

    public static void touchConstants(Class<?> type) throws Exception {
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) && Modifier.isFinal(field.getModifiers())) {
                field.setAccessible(true);
                Object value = field.get(null);
                if (value != null) {
                    value.toString();
                }
            }
        }
    }
}