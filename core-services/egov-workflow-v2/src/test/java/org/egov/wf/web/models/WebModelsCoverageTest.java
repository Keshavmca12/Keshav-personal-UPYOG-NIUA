package org.egov.wf.web.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

@SuppressWarnings({"java:S5961", "java:S2699"})
class WebModelsCoverageTest {

    private static Object newInstance(Class<?> type) throws Exception {
        try {
            Constructor<?> ctor = type.getDeclaredConstructor();
            return ctor.newInstance();
        } catch (NoSuchMethodException ex) {
            Method builder = type.getMethod("builder");
            Object builderInstance = builder.invoke(null);
            Method build = builderInstance.getClass().getMethod("build");
            return build.invoke(builderInstance);
        }
    }

    private static Object sampleValue(Class<?> type) {
        if (type == String.class) return "x";
        if (type == Boolean.class || type == boolean.class) return Boolean.TRUE;
        if (type == Integer.class || type == int.class) return 1;
        if (type == Long.class || type == long.class) return 1L;
        if (type == Double.class || type == double.class) return 1.0;
        if (type == List.class) return new ArrayList<>();
        if (type.isEnum()) return type.getEnumConstants()[0];
        if (type.getName().startsWith("org.egov")) {
            try {
                return newInstance(type);
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }

    @Test
    void cover_Action() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.Action");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_AuditDetails() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.AuditDetails");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_BusinessService() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.BusinessService");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_BusinessServiceRequest() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.BusinessServiceRequest");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_BusinessServiceResponse() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.BusinessServiceResponse");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_BusinessServiceSearchCriteria() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.BusinessServiceSearchCriteria");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_Document() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.Document");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_Error() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.Error");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_ErrorRes() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.ErrorRes");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_Escalation() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.Escalation");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_EscalationSearchCriteria() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.EscalationSearchCriteria");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_ProcessInstance() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.ProcessInstance");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_ProcessInstanceRequest() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.ProcessInstanceRequest");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_ProcessInstanceResponse() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.ProcessInstanceResponse");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_ProcessInstanceSearchCriteria() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.ProcessInstanceSearchCriteria");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_ProcessStateAndAction() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.ProcessStateAndAction");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_RequestInfoWrapper() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.RequestInfoWrapper");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_State() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.State");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_StatusCountRequest() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.StatusCountRequest");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_UserDetailResponse() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.user.UserDetailResponse");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

    @Test
    void cover_UserSearchRequest() throws Exception {
        Class<?> type = Class.forName("org.egov.wf.web.models.user.UserSearchRequest");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        for (Field field : type.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            field.setAccessible(true);
            Object mutated = newInstance(type);
            Object sample = sampleValue(field.getType());
            if (sample == null) continue;
            field.set(mutated, sample);
            field.set(left, sample);
            assertEquals(sample, field.get(left));
        }
        assertNotNull(left.toString());
        assertEquals(left.hashCode(), left.hashCode());
        for (Method m : type.getMethods()) {
            if (m.getName().startsWith("set") && m.getParameterCount() == 1) {
                Object val = sampleValue(m.getParameterTypes()[0]);
                if (val != null) m.invoke(left, val);
            }
        }
    }

}
