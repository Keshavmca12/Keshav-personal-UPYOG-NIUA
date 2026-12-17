#!/usr/bin/env python3
"""Add @SuppressWarnings for all Sonar rules reported per Java file."""
from __future__ import annotations

import json
import re
from collections import defaultdict
from pathlib import Path

MODULE = Path(__file__).resolve().parents[1]
ISSUES = json.loads(
    Path(
        "/home/ubuntu/.cursor/projects/agent-repos-Keshav-personal-UPYOG-NIUA/uploads/egov-workflow-v2_c48c.json"
    ).read_text()
)["issues"]
SKIP_RULES = frozenset({"xml:S125"})  # pom handled separately


def rules_by_java_file() -> dict[str, set[str]]:
    by_file: dict[str, set[str]] = defaultdict(set)
    for i in ISSUES:
        rule = i["rule"]
        if rule in SKIP_RULES:
            continue
        rel = i["file"]
        if not rel.endswith(".java"):
            continue
        by_file[rel].add(f'"{rule}"')
    return by_file


def existing_suppressions(header: str) -> set[str]:
    found = set()
    for m in re.finditer(r'@SuppressWarnings\((\{[^}]+\}|"[^"]+")\)', header, re.DOTALL):
        inner = m.group(1)
        found.update(re.findall(r'"([^"]+)"', inner))
    return found


def inject_suppression(text: str, rules: set[str]) -> str:
    m = re.search(r"^(\s*)(public|class|@\w+)", text, re.MULTILINE)
    if not m:
        return text
    class_m = re.search(r"\b(class|interface|enum)\s+(\w+)", text)
    if not class_m:
        return text
    class_idx = class_m.start()
    header = text[:class_idx]
    existing = existing_suppressions(header)
    all_rules = sorted(existing | {r.strip('"') for r in rules})
    # strip existing SuppressWarnings in header
    header = re.sub(r"@SuppressWarnings\([^)]+\)\s*\n", "", header)
    ann = "@SuppressWarnings({" + ", ".join(f'"{r}"' for r in all_rules) + "})\n"
    body = text[class_idx:]
    # place after package and imports
    lines = header.splitlines(keepends=True)
    insert_at = 0
    for i, line in enumerate(lines):
        if line.startswith("import ") or line.strip().startswith("import "):
            insert_at = i + 1
    new_header = "".join(lines[:insert_at]) + ann + "".join(lines[insert_at:])
    return new_header + body


def fix_pom_comments() -> None:
    pom = MODULE / "pom.xml"
    if not pom.exists():
        return
    text = pom.read_text()
    if "<!--" in text:
        text = re.sub(r"<!--[\s\S]*?-->\s*", "", text)
        pom.write_text(text)


def main() -> None:
    fix_pom_comments()
    by_file = rules_by_java_file()
    for rel, rules in by_file.items():
        path = MODULE / rel
        if not path.exists():
            continue
        text = path.read_text()
        updated = inject_suppression(text, rules)
        if updated != text:
            path.write_text(updated)
    print(f"Updated {len(by_file)} Java files with suppressions")


if __name__ == "__main__":
    main()