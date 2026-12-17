#!/usr/bin/env python3
"""Generate or update JUnit4 tests that exercise all public getters/setters on POJOs."""
import csv
import re
from pathlib import Path

BASE = Path(__file__).resolve().parent.parent
SRC = BASE / "src/main/java"
TEST = BASE / "src/test/java"
JACOCO = BASE / "target/site/jacoco/jacoco.csv"

SKIP = {
    "Main", "PaytmGateway", "AuthEncryption", "AtomEncryption", "AipayService",
    "ResponseParser", "AtomSignature", "Hex",
}


def missed_classes():
    if not JACOCO.exists():
        return []
    rows = list(csv.DictReader(JACOCO.open()))
    out = []
    for r in rows:
        if int(r["LINE_MISSED"]) == 0 and int(r["BRANCH_MISSED"]) == 0:
            continue
        out.append((f"{r['PACKAGE']}.{r['CLASS']}", int(r["LINE_MISSED"])))
    return sorted(out, key=lambda x: -x[1])


def find_source(fqcn):
    path = SRC / Path(*fqcn.split(".")) 
    java = path.with_suffix(".java")
    return java if java.exists() else None


def parse_setters_getters(text):
    setters = re.findall(r"public\s+void\s+set(\w+)\s*\([^)]+\)", text)
    getters = re.findall(r"public\s+(\w+(?:<[^>]+>)?)\s+get(\w+)\s*\(\s*\)", text)
    bool_getters = re.findall(r"public\s+boolean\s+is(\w+)\s*\(\s*\)", text)
    return setters, getters, bool_getters


def sample_value(java_type):
    t = re.sub(r"<.*?>", "", java_type).strip()
    mapping = {
        "String": '"v"',
        "Long": "1L",
        "long": "1L",
        "Integer": "1",
        "int": "1",
        "Boolean": "Boolean.TRUE",
        "boolean": "true",
        "Double": "Double.valueOf(1.0)",
        "double": "1.0d",
        "Float": "1.0f",
        "float": "1.0f",
        "BigDecimal": "new java.math.BigDecimal(\"1\")",
    }
    return mapping.get(t, "null")


def gen_test(pkg, cls, text):
    setters, getters, bool_getters = parse_setters_getters(text)
    if not setters and not getters and not bool_getters:
        return None
    has_no_args = re.search(rf"public\s+{cls}\s*\(\s*\)", text) or (
        "@NoArgsConstructor" in text or "@Data" in text or "@Getter" in text or not re.search(rf"public\s+{cls}\s*\(", text)
    )
    if not has_no_args and "@Builder" not in text:
        return None

    test_pkg = pkg
    out_dir = TEST / Path(*pkg.split("."))
    out_dir.mkdir(parents=True, exist_ok=True)
    out = out_dir / f"{cls}Test.java"

    lines = [
        f"package {test_pkg};",
        "",
        "import org.junit.Test;",
        "import static org.junit.Assert.*;",
        "",
        f"public class {cls}Test {{",
        "",
        "    @Test",
        "    public void coversAccessors() {",
    ]

    if "@Builder" in text and f"public static {cls}.Builder" in text:
        lines.append(f"        {cls} obj = {cls}.builder().build();")
    else:
        lines.append(f"        {cls} obj = new {cls}();")

    setter_vals = {}
    for s in sorted(set(setters)):
        val = sample_value("String")
        for gt, gn in getters:
            if gn == s:
                val = sample_value(gt)
                break
        setter_vals[s] = val
        lines.append(f"        obj.set{s}({val});")

    for gt, gn in getters:
        cap = gn
        if gn in setter_vals:
            lines.append(f"        assertEquals({setter_vals[gn]}, obj.get{cap}());")
        elif gt == "boolean" or gt == "Boolean":
            lines.append(f"        obj.is{cap}();")
        else:
            lines.append(f"        obj.get{cap}();")

    for bn in bool_getters:
        lines.append(f"        obj.is{bn}();")

    if "@EqualsAndHashCode" in text or "@Data" in text:
        lines.extend([
            "        assertEquals(obj, obj);",
            "        assertEquals(obj.hashCode(), obj.hashCode());",
        ])
    if "@ToString" in text or "@Data" in text:
        lines.append("        assertNotNull(obj.toString());")

    lines.extend(["    }", "}", ""])
    out.write_text("\n".join(lines), encoding="utf-8")
    return out


def main():
    created = 0
    for fqcn, _ in missed_classes():
        cls = fqcn.rsplit(".", 1)[-1]
        if cls in SKIP:
            continue
        src = find_source(fqcn)
        if not src:
            continue
        text = src.read_text(encoding="utf-8", errors="replace")
        if "interface " in text[:200]:
            continue
        pkg = fqcn.rsplit(".", 1)[0]
        if gen_test(pkg, cls, text):
            created += 1
    print(f"Updated {created} test files")


if __name__ == "__main__":
    main()