#!/usr/bin/env python3
from pathlib import Path

MAIN = Path(__file__).resolve().parents[1] / "src/main/java/org/egov/user/web/adapters/errors"
TEST = Path(__file__).resolve().parents[1] / "src/test/java/org/egov/user/web/adapters/errors"
TEST.mkdir(parents=True, exist_ok=True)

TEMPLATE = '''package org.egov.user.web.adapters.errors;

import org.egov.common.contract.response.ErrorResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class {name}Test {{

    @Test
    void adapt_buildsErrorResponse() {{
        {name} handler = new {name}();
        ErrorResponse response = handler.adapt({adapt_arg});
        assertNotNull(response, "error response");
        assertNotNull(response.getError(), "error body");
        assertTrue(response.getError().getCode() > 0, "HTTP status code");
        assertNotNull(response.getError().getMessage(), "error message");
    }}
}}
'''

for src in sorted(MAIN.glob("*.java")):
    name = src.stem
    if name in ("ErrorAdapter", "UserInvalidUpdatePasswordRequest"):
        continue
    test = TEST / f"{name}Test.java"
    if test.exists():
        continue
    text = src.read_text()
    if "implements ErrorAdapter" not in text and "class " + name not in text:
        continue
    # derive adapt arg type from ErrorAdapter<XXX>
    import re
    m = re.search(r"implements ErrorAdapter<([^>]+)>", text)
    adapt_arg = "null"
    if m:
        t = m.group(1).strip()
        if t == "Void":
            adapt_arg = "null"
        elif "Exception" in name or "Exception" in t:
            adapt_arg = "null"
        else:
            adapt_arg = "null"
    test.write_text(TEMPLATE.format(name=name, adapt_arg=adapt_arg), encoding="utf-8")
    print("wrote", test.name)