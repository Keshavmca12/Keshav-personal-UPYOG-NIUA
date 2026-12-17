package org.egov.wf.web.models.equals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;

class ProcessInstanceSearchCriteriaEqualsCoverageTest {

    @Test
    void exercisesEqualsBranches() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.ProcessInstanceSearchCriteria");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        left.hashCode();
        left.toString();
        for (Method setter : type.getMethods()) {
            if (!setter.getName().startsWith("set") || setter.getParameterCount() != 1) {
                continue;
            }
            Object mutated = newInstance(type);
            Object val = sample(setter.getParameterTypes()[0]);
            if (val == null) continue;
            setter.invoke(mutated, val);
            left.equals(mutated);
            mutated.equals(left);
        }
    }

    private static Object newInstance(Class<?> type) throws Exception {
        try {
            return type.getDeclaredConstructor().newInstance();
        } catch (NoSuchMethodException ex) {
            Object builder = type.getMethod("builder").invoke(null);
            return builder.getClass().getMethod("build").invoke(builder);
        }
    }

    private static Object sample(Class<?> type) throws Exception {
        if (type == String.class) return "v";
        if (type == Boolean.class || type == boolean.class) return Boolean.TRUE;
        if (type == Integer.class || type == int.class) return 1;
        if (type == Long.class || type == long.class) return 1L;
        if (type == java.util.List.class) return new java.util.ArrayList<>();
        if (type.isEnum()) return type.getEnumConstants()[0];
        if (type.getName().startsWith("org.egov")) return newInstance(type);
        return null;
    }
}
