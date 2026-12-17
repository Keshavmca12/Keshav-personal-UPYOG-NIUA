#!/usr/bin/env python3
"""Generate minimal JUnit5 tests for domain exception classes."""
from pathlib import Path

MAIN = Path(__file__).resolve().parents[1] / "src/main/java/org/egov/user/domain/exception"
TEST = Path(__file__).resolve().parents[1] / "src/test/java/org/egov/user/domain/exception"
TEST.mkdir(parents=True, exist_ok=True)

for src in sorted(MAIN.glob("*.java")):
    name = src.stem
    test_file = TEST / f"{name}Test.java"
    if test_file.exists():
        continue
    content = src.read_text(encoding="utf-8")
    # find constructor args
    import re
    m = re.search(rf"public\s+{name}\s*\(([^)]*)\)", content)
    if not m:
        continue
    params = m.group(1).strip()
    if not params:
        ctor = f"new {name}()"
    else:
        # minimal args: strings, ints, or criteria objects
        parts = []
        for p in params.split(","):
            p = p.strip()
            typ = p.rsplit(" ", 1)[0] if " " in p else "Object"
            if "String" in typ:
                parts.append('"msg"')
            elif "int" in typ or "Integer" in typ or "long" in typ or "Long" in typ:
                parts.append("1")
            elif "UserSearchCriteria" in typ:
                parts.append("org.egov.user.domain.model.UserSearchCriteria.builder().build()")
            elif "Throwable" in typ:
                parts.append("new RuntimeException(\"cause\")")
            else:
                parts.append("null")
        ctor = f"new {name}({', '.join(parts)})"

    test_file.write_text(
        f"""package org.egov.user.domain.exception;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class {name}Test {{

    @Test
    void shouldConstructAndExposeType() {{
        {name} ex = {ctor};
        assertNotNull(ex, "exception instance");
        assertTrue(ex instanceof RuntimeException, "runtime exception type");
    }}
}}
""",
        encoding="utf-8",
    )
    print("Wrote", test_file.name)