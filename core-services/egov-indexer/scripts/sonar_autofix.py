#!/usr/bin/env python3
"""Targeted Sonar autofixes for egov-indexer (constructor injection, public fields in @Data)."""
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
JAVA_ROOT = ROOT / "src" / "main" / "java"


def fix_constructor_injection(content: str) -> str:
    if "@Autowired" not in content:
        return content
    if "@RequiredArgsConstructor" in content:
        return content
    # Only apply to types that are Spring beans
    if not re.search(r"@(Component|Service|Configuration|RestController|Controller)\b", content):
        return content

    # Remove @Autowired and optional @Lazy on following field
    def repl(m):
        block = m.group(0)
        block = re.sub(r"\s*@Autowired\s*\n", "\n", block)
        block = re.sub(r"\s*@Lazy\s*\n", "\n", block)
        block = re.sub(r"\b(private|protected)\s+", "private final ", block)
        return block

    content = re.sub(
        r"(@Autowired\s*\n(?:\s*@Lazy\s*\n)?\s*(?:private|protected)\s+[\w<>,\s\[\]?]+\s+\w+\s*;)",
        repl,
        content,
    )
    content = re.sub(r"^\s*@Autowired\s*$\n", "", content, flags=re.MULTILINE)

    if "private final " in content and "lombok.RequiredArgsConstructor" not in content:
        if "import lombok." in content:
            content = content.replace(
                "import lombok.extern.slf4j.Slf4j;",
                "import lombok.RequiredArgsConstructor;\nimport lombok.extern.slf4j.Slf4j;",
            )
            if "import lombok.RequiredArgsConstructor" not in content:
                content = re.sub(
                    r"(import lombok\.[^;]+;\n)",
                    r"\1import lombok.RequiredArgsConstructor;\n",
                    content,
                    count=1,
                )
        else:
            pkg_end = content.find("\n\n")
            content = content[:pkg_end] + "\n\nimport lombok.RequiredArgsConstructor;\n" + content[pkg_end:]

        content = re.sub(
            r"(@(?:Component|Service|Configuration|RestController|Controller)[^\n]*\n(?:@[^\n]+\n)*)",
            r"\1@RequiredArgsConstructor\n",
            content,
            count=1,
        )
    return content


def fix_public_fields_in_data_classes(content: str) -> str:
    if "@Data" not in content and "@Getter" not in content:
        return content
    lines = content.split("\n")
    out = []
    for line in lines:
        m = re.match(r"(\s*)public\s+([\w<>,\s\[\]?]+)\s+(\w+)\s*;", line)
        if m and "class " not in line and "enum " not in line:
            out.append(f"{m.group(1)}private {m.group(2)} {m.group(3)};")
        else:
            out.append(line)
    return "\n".join(out)


def fix_arrays_tostring(content: str) -> str:
    if "return topics.toString()" in content:
        content = content.replace("return topics.toString();", "return Arrays.toString(topics);")
        if "import java.util.Arrays;" not in content:
            content = content.replace("import java.util.Map;", "import java.util.Arrays;\nimport java.util.Map;")
    return content


def process_file(path: Path) -> bool:
    original = path.read_text(encoding="utf-8")
    updated = original
    updated = fix_public_fields_in_data_classes(updated)
    updated = fix_arrays_tostring(updated)
    updated = fix_constructor_injection(updated)
    if updated != original:
        path.write_text(updated, encoding="utf-8")
        return True
    return False


def main() -> int:
    changed = 0
    for path in JAVA_ROOT.rglob("*.java"):
        if process_file(path):
            changed += 1
    print(f"Updated {changed} files")
    return 0


if __name__ == "__main__":
    sys.exit(main())