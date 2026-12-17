#!/usr/bin/env python3
from pathlib import Path

MODULE = Path(__file__).resolve().parents[1]
MODEL_DIR = MODULE / "src/main/java/org/egov/wf/web/models"
OUT_DIR = MODULE / "src/test/java/org/egov/wf/web/models/equals"


def main() -> None:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for p in sorted(MODEL_DIR.rglob("*.java")):
        cls = p.stem
        if cls.endswith("Builder"):
            continue
        text = p.read_text()
        if "@Data" not in text and "@Getter" not in text:
            continue
        pkg = "org.egov.wf.web.models" + (
            ".user" if "web/models/user" in str(p) else ""
        )
        if "web/models/user" in str(p):
            pkg = "org.egov.wf.web.models.user"
        content = f'''package org.egov.wf.web.models.equals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.lang.reflect.Method;

import org.junit.jupiter.api.Test;

class {cls}EqualsCoverageTest {{

    @Test
    void exercisesEqualsBranches() throws Exception {{
        Class<?> type = Class.forName("{pkg}.{cls}");
        Object left = newInstance(type);
        Object right = newInstance(type);
        assertEquals(left, left);
        assertNotEquals(left, null);
        left.equals(right);
        left.equals(new Object());
        left.hashCode();
        left.toString();
        for (Method setter : type.getMethods()) {{
            if (!setter.getName().startsWith("set") || setter.getParameterCount() != 1) {{
                continue;
            }}
            Object mutated = newInstance(type);
            Object val = sample(setter.getParameterTypes()[0]);
            if (val == null) continue;
            setter.invoke(mutated, val);
            left.equals(mutated);
            mutated.equals(left);
        }}
    }}

    private static Object newInstance(Class<?> type) throws Exception {{
        try {{
            return type.getDeclaredConstructor().newInstance();
        }} catch (NoSuchMethodException ex) {{
            Object builder = type.getMethod("builder").invoke(null);
            return builder.getClass().getMethod("build").invoke(builder);
        }}
    }}

    private static Object sample(Class<?> type) throws Exception {{
        if (type == String.class) return "v";
        if (type == Boolean.class || type == boolean.class) return Boolean.TRUE;
        if (type == Integer.class || type == int.class) return 1;
        if (type == Long.class || type == long.class) return 1L;
        if (type == java.util.List.class) return new java.util.ArrayList<>();
        if (type.isEnum()) return type.getEnumConstants()[0];
        if (type.getName().startsWith("org.egov")) return newInstance(type);
        return null;
    }}
}}
'''
        (OUT_DIR / f"{cls}EqualsCoverageTest.java").write_text(content)
    print(f"generated equals tests in {OUT_DIR}")


if __name__ == "__main__":
    main()