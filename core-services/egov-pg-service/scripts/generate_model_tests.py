#!/usr/bin/env python3
"""Generate JUnit4 model tests for egov-pg-service POJOs and enums."""
import os
import re
from pathlib import Path

BASE = Path(__file__).resolve().parent.parent
MODEL_DIRS = [
    BASE / "src/main/java/org/egov/pg/models",
    BASE / "src/main/java/org/egov/pg/web/models",
    BASE / "src/main/java/org/egov/pg/service/gateways/nttdata",
    BASE / "src/main/java/org/egov/pg/service/gateways/paytm",
    BASE / "src/main/java/org/egov/pg/config",
]
TEST_ROOT = BASE / "src/test/java"

SIMPLE_VALUES = {
    "String": '"test"',
    "Long": "1L",
    "long": "1L",
    "Integer": "1",
    "int": "1",
    "Boolean": "true",
    "boolean": "true",
    "BigDecimal": "java.math.BigDecimal.ONE",
    "Double": "1.0",
    "double": "1.0",
    "Float": "1.0f",
    "float": "1.0f",
    "Object": "new Object()",
    "Map": "java.util.Collections.emptyMap()",
    "List": "java.util.Collections.emptyList()",
    "Set": "java.util.Collections.emptySet()",
    "JsonNode": "null",
    "Gateway": "org.mockito.Mockito.mock(org.egov.pg.service.Gateway.class)",
    "RequestInfo": "new org.egov.common.contract.request.RequestInfo()",
    "User": "org.egov.pg.web.models.User.builder().name(\"n\").mobileNumber(\"9\").tenantId(\"t\").build()",
    "Transaction": "org.egov.pg.models.Transaction.builder().tenantId(\"pb\").txnAmount(\"1\").billId(\"b\").consumerCode(\"c\").taxAndPayments(java.util.Collections.emptyList()).productInfo(\"p\").gateway(\"gw\").callbackUrl(\"http://x\").user(org.egov.pg.web.models.User.builder().name(\"n\").mobileNumber(\"9\").tenantId(\"t\").build()).build()",
    "Date": "new java.util.Date(1L)",
}


def read_text(path):
    return path.read_text(encoding="utf-8", errors="replace")


def has_annotation(text, name):
    return re.search(rf"@{name}\b", text) is not None


def package_name(text):
    m = re.search(r"^package\s+([\w.]+)\s*;", text, re.M)
    return m.group(1) if m else None


def top_level_type(text):
    m = re.search(r"public\s+(enum|class)\s+(\w+)", text)
    return (m.group(1), m.group(2)) if m else (None, None)


def enum_constants(text):
    """Parse simple enum constants at top level."""
    kind, name = top_level_type(text)
    if kind != "enum":
        return []
    body = text.split("{", 1)[1] if "{" in text else ""
    # stop at first method or inner enum
    cut = re.search(r";\s*\n\s*(private|public|@)", body)
    if cut:
        body = body[: cut.start()]
    constants = []
    for part in re.split(r",", body):
        part = part.strip()
        if not part or part.startswith("/*") or part.startswith("*"):
            continue
        m = re.match(r"(\w+)", part)
        if m:
            constants.append(m.group(1))
    return constants


def from_value_method(text, enum_name):
    pattern = rf"public\s+static\s+{enum_name}\s+fromValue\s*\([^)]+\)\s*\{{"
    return re.search(pattern, text) is not None


def json_value_to_string(text, enum_name):
    # toString returns String.valueOf(value) vs name()
    block = re.search(rf"public\s+enum\s+{enum_name}[^{{]*\{{(.*)\n\s*\}}", text, re.S)
    if not block:
        return "value"
    if "return name()" in block.group(1):
        return "name"
    return "value"


def builder_fields(text):
    """Fields with private Type name - prefer String fields for builder."""
    fields = []
    for m in re.finditer(
        r"private\s+([\w.<>,\s]+?)\s+(\w+)\s*(?:=|;)",
        text,
    ):
        ftype = m.group(1).strip()
        fname = m.group(2)
        if fname in ("value", "name", "category", "serialVersionUID"):
            continue
        if "Enum" in ftype or ftype.endswith("Enum"):
            continue
        fields.append((ftype, fname))
    # prefer strings
    fields.sort(key=lambda x: (0 if x[0] == "String" else 1, x[1]))
    return fields[:12]


def has_public_constructor(text, class_name):
    return re.search(rf"\bpublic\s+{class_name}\s*\(", text) is not None


def java_value(ftype):
    ftype = re.sub(r"<.*?>", "", ftype).strip()
    if ftype in SIMPLE_VALUES:
        return SIMPLE_VALUES[ftype]
    if ftype.endswith("Enum"):
        return "null"
    if ftype[0].isupper():
        return f"null /* {ftype} */"
    return "null"


def gen_enum_test(pkg, enum_name, text, rel_path):
    constants = enum_constants(text)
    test_pkg = pkg
    test_class = f"{enum_name}Test"
    out_dir = TEST_ROOT / Path(rel_path).parent
    out_dir.mkdir(parents=True, exist_ok=True)
    out_file = out_dir / f"{test_class}.java"

    lines = [
        f"package {test_pkg};",
        "",
        "import org.junit.Test;",
        "import org.junit.runner.RunWith;",
        "import org.mockito.junit.MockitoJUnitRunner;",
        "",
        "import static org.junit.Assert.*;",
        "",
        f"@RunWith(MockitoJUnitRunner.class)",
        f"public class {test_class} {{",
        "",
        "    @Test",
        "    public void testValuesAndValueOf() {",
        f"        assertEquals({len(constants)}, {enum_name}.values().length);",
    ]
    for c in constants:
        lines.append(f"        assertNotNull({enum_name}.valueOf(\"{c}\"));")
    lines.append("    }")
    lines.append("")

    if from_value_method(text, enum_name):
        lines.extend(["    @Test", f"    public void testFromValue() {{"])
        for c in constants:
            # try to get string value from enum definition
            vm = re.search(rf"{c}\s*\(\s*\"([^\"]+)\"\s*\)", text)
            if vm:
                val = vm.group(1)
                lines.append(f'        assertEquals({enum_name}.{c}, {enum_name}.fromValue("{val}"));')
            elif re.search(rf"^\s*{c}\s*,", text, re.M):
                lines.append(f'        assertEquals({enum_name}.{c}, {enum_name}.fromValue("{c}"));')
        lines.append(f'        assertNull({enum_name}.fromValue("UNKNOWN_VALUE_XYZ"));')
        lines.append("    }")
        lines.append("")

    if re.search(r"public\s+static\s+boolean\s+contains\s*\(", text):
        lines.extend([
            "    @Test",
            "    public void testContains() {",
            f"        assertTrue({enum_name}.contains(\"{constants[0]}\"));",
            "        assertFalse({}.contains(\"not_a_real_constant\"));".format(enum_name),
            "    }",
            "",
        ])

    if re.search(r"public\s+String\s+getValue\s*\(", text):
        lines.extend([
            "    @Test",
            "    public void testGetValue() {",
            f"        assertNotNull({enum_name}.{constants[0]}.getValue());",
            "    }",
            "",
        ])

    if re.search(r"public\s+String\s+getName\s*\(", text):
        lines.extend([
            "    @Test",
            "    public void testGetNameAndToString() {",
            f"        assertNotNull({enum_name}.{constants[0]}.getName());",
            f"        assertNotNull({enum_name}.{constants[0]}.toString());",
            "    }",
            "",
        ])

    if enum_name == "InstrumentStatusEnum":
        lines.extend([
            "    @Test",
            "    public void testCategoryAndStatusesByCategory() {",
            "        assertTrue(InstrumentStatusEnum.APPROVED.isCategory(InstrumentStatusEnum.Category.OPEN));",
            "        assertTrue(InstrumentStatusEnum.REJECTED.isCategory(InstrumentStatusEnum.Category.CLOSED));",
            "        assertFalse(InstrumentStatusEnum.statusesByCategory(InstrumentStatusEnum.Category.OPEN).isEmpty());",
            "        assertFalse(InstrumentStatusEnum.statusesByCategory(InstrumentStatusEnum.Category.CLOSED).isEmpty());",
            "    }",
            "",
        ])

    if not re.search(r"public\s+String\s+getName", text) and re.search(r"toString\s*\(", text):
        lines.extend([
            "    @Test",
            "    public void testToString() {",
            f"        assertNotNull({enum_name}.{constants[0]}.toString());",
            "    }",
            "",
        ])

    lines.append("}")
    out_file.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return out_file


def gen_class_test(pkg, class_name, text, rel_path):
    test_pkg = pkg
    test_class = f"{class_name}Test"
    out_dir = TEST_ROOT / Path(rel_path).parent
    out_dir.mkdir(parents=True, exist_ok=True)
    out_file = out_dir / f"{test_class}.java"

    imports = {
        "org.junit.Test",
        "org.junit.runner.RunWith",
        "org.mockito.junit.MockitoJUnitRunner",
        "static org.junit.Assert.*",
    }
    extra_imports = []

    has_builder = has_annotation(text, "Builder")
    has_data = has_annotation(text, "Data")
    has_setter = has_annotation(text, "Setter") or has_data
    has_getter = has_annotation(text, "Getter") or has_data
    has_eq = has_annotation(text, "EqualsAndHashCode")
    has_to_string = has_annotation(text, "ToString") or has_data
    has_no_args = has_annotation(text, "NoArgsConstructor") or has_data
    has_all_args = has_annotation(text, "AllArgsConstructor")
    implicit_no_args = (has_no_args or not has_public_constructor(text, class_name)) and not has_all_args

    fields = builder_fields(text)
    inner_enums = re.findall(r"public\s+enum\s+(\w+)", text)

    lines = [f"package {test_pkg};", ""]

    if class_name == "GatewayStatus":
        extra_imports.append("org.egov.pg.service.Gateway")
        extra_imports.append("static org.mockito.Mockito.mock")
    if "RequestInfoWrapper" in class_name:
        extra_imports.append("org.egov.common.contract.request.RequestInfo")

    for imp in sorted(imports):
        if imp.startswith("static"):
            lines.append(f"import {imp};")
        else:
            lines.append(f"import {imp};")
    for imp in extra_imports:
        lines.append(f"import {imp};")
    if has_builder and pkg.startswith("org.egov.pg.models") and "BigDecimal" in text:
        lines.append("import java.math.BigDecimal;")
    lines.append("")
    lines.append("@RunWith(MockitoJUnitRunner.class)")
    lines.append(f"public class {test_class} {{")
    lines.append("")

    if has_builder and fields:
        lines.append("    @Test")
        lines.append("    public void testBuilderGettersAndSetters() {")
        lines.append(f"        {class_name} built = {class_name}.builder()")
        used = []
        for ftype, fname in fields:
            if fname in used:
                continue
            val = java_value(ftype)
            if "null /*" in val and ftype not in ("String",):
                continue
            lines.append(f"                .{fname}({val})")
            used.append(fname)
        if not used:
            lines.append("                .build();")
        else:
            lines.append("                .build();")
        lines.append(f"        assertNotNull(built);")
        if has_getter and used:
            for _, fname in fields[:1]:
                if fname in used:
                    val0 = java_value(fields[0][0])
                    lines.append(f"        assertTrue(java.util.Objects.equals({val0}, built.get{fname[0].upper()}{fname[1:]}()));")
                    break
        if has_setter and used:
            fname = used[0]
            ftype = next(t for t, n in fields if n == fname)
            lines.append(f"        built.set{fname[0].upper()}{fname[1:]}({java_value(ftype)});")
        lines.append("    }")
        lines.append("")
    elif implicit_no_args and (has_setter or has_getter) and fields and not has_builder:
        lines.append("    @Test")
        lines.append("    public void testGettersAndSetters() {")
        lines.append(f"        {class_name} obj = new {class_name}();")
        for ftype, fname in fields:
            val = java_value(ftype)
            if "null /*" in val:
                continue
            cap = fname[0].upper() + fname[1:]
            if has_setter and re.search(rf"void\s+set{cap}\s*\(", text):
                lines.append(f"        obj.set{cap}({val});")
            if has_getter and re.search(rf"\w+\s+get{cap}\s*\(", text):
                lines.append(f"        assertTrue(java.util.Objects.equals({val}, obj.get{cap}()));")
        lines.append("        assertNotNull(obj);")
        lines.append("    }")
        lines.append("")
    elif has_all_args and class_name == "GatewayStatus":
        lines.extend([
            "    @Test",
            "    public void testAllArgsConstructorAndToString() {",
            "        Gateway gateway = mock(Gateway.class);",
            "        GatewayStatus status = new GatewayStatus(gateway, true);",
            "        assertTrue(status.isActive());",
            "        assertEquals(gateway, status.getGateway());",
            "        assertNotNull(status.toString());",
            "    }",
            "",
        ])
    elif implicit_no_args:
        lines.extend([
            "    @Test",
            "    public void testInstantiation() {",
            f"        assertNotNull(new {class_name}());",
            "    }",
            "",
        ])
    else:
        lines.extend([
            "    @Test",
            "    public void testInstantiation() {",
            f"        // no accessible constructor for {class_name}",
            "    }",
            "",
        ])

    if has_data and fields:
        lines.extend([
            "    @Test",
            "    public void testEqualsHashCodeAndBranches() {",
            f"        {class_name} a = new {class_name}();",
            f"        {class_name} b = new {class_name}();",
            "        assertEquals(a, b);",
            "        assertEquals(a.hashCode(), b.hashCode());",
            "        assertNotEquals(a, null);",
            "        assertNotEquals(a, new Object());",
        ])
        for ftype, fname in fields:
            val = java_value(ftype)
            if "null /*" in val:
                continue
            cap = fname[0].upper() + fname[1:]
            if re.search(rf"void\s+set{cap}\s*\(", text):
                lines.append(f"        b = new {class_name}();")
                lines.append(f"        b.set{cap}({val});")
                lines.append("        assertNotEquals(a, b);")
        lines.append("    }")
        lines.append("")

    if has_eq and has_builder and not has_data:
        lines.extend([
            "    @Test",
            "    public void testEqualsAndHashCode() {",
            f"        {class_name} a = {class_name}.builder().build();",
            f"        {class_name} b = {class_name}.builder().build();",
            "        assertEquals(a, b);",
            "        assertEquals(a.hashCode(), b.hashCode());",
            "    }",
            "",
        ])

    if has_to_string and has_builder and class_name != "GatewayStatus":
        lines.extend([
            "    @Test",
            "    public void testToString() {",
            f"        assertNotNull({class_name}.builder().build().toString());",
            "    }",
            "",
        ])

    for ienum in inner_enums:
        if from_value_method(text, ienum):
            lines.extend([
                "    @Test",
                f"    public void test{ienum}FromValue() {{",
                f"        assertNull({class_name}.{ienum}.fromValue(\"UNKNOWN\"));",
            ])
            # extract constants for inner enum
            block_m = re.search(rf"public\s+enum\s+{ienum}\s*\{{([^}}]+)\}}", text, re.S)
            if block_m:
                for cm in re.finditer(r"(\w+)\s*\(\s*\"([^\"]+)\"\s*\)", block_m.group(1)):
                    lines.append(
                        f'        assertEquals({class_name}.{ienum}.{cm.group(1)}, {class_name}.{ienum}.fromValue("{cm.group(2)}"));'
                    )
            lines.append("    }")
            lines.append("")

            if re.search(rf"enum\s+{ienum}[^{{]*\{{[^}}]*static\s+boolean\s+contains", text, re.S):
                lines.extend([
                    "    @Test",
                    f"    public void test{ienum}Contains() {{",
                    f"        assertTrue({class_name}.{ienum}.contains(\"ACTIVE\"));",
                    "    }",
                    "",
                ])

    if "addBillDetail" in text:
        lines.extend([
            "    @Test",
            "    public void testAddBillDetail() {",
            "        Bill bill = Bill.builder().build();",
            "        BillDetail detail = BillDetail.builder().id(\"d1\").build();",
            "        assertTrue(bill.addBillDetail(detail));",
            "        assertFalse(bill.addBillDetail(detail));",
            "        assertEquals(1, bill.getBillDetails().size());",
            "    }",
            "",
        ])

    lines.append("}")
    out_file.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return out_file


SKIP_FILES = {
    "Main.java",
    "QuartzConfig.java",
    "AutowiringSpringBeanJobFactory.java",
    "Hex.java",
    "AuthEncryption.java",
    "AtomEncryption.java",
    "AtomSignature.java",
    "AipayService.java",
    "NttdataGateway.java",
    "NttdataUtils.java",
}


def main():
    created = []
    for model_dir in MODEL_DIRS:
        for path in sorted(model_dir.rglob("*.java")):
            if path.name in SKIP_FILES or path.name.endswith("Gateway.java"):
                continue
            if "gateways" in path.parts and path.name.endswith("Utils.java") and "nttdata" not in str(path):
                continue
            text = read_text(path)
            pkg = package_name(text)
            kind, type_name = top_level_type(text)
            if not pkg or not type_name:
                continue
            rel = path.relative_to(BASE / "src/main/java")
            if kind == "enum":
                created.append(gen_enum_test(pkg, type_name, text, rel))
            else:
                created.append(gen_class_test(pkg, type_name, text, rel))
    print(f"Generated {len(created)} test files")
    for p in created:
        print(p.relative_to(BASE))


if __name__ == "__main__":
    main()