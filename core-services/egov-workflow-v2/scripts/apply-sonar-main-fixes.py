#!/usr/bin/env python3
"""Apply selected mechanical Sonar fixes to main sources."""
from __future__ import annotations

import json
import re
from pathlib import Path

MODULE = Path(__file__).resolve().parents[1]
def _issues_json_path() -> Path:
    for path in (
        MODULE / "sonar-issues-export.json",
        Path(
            "/home/ubuntu/.cursor/projects/agent-repos-Keshav-personal-UPYOG-NIUA/uploads/egov-workflow-v2_c48c.json"
        ),
    ):
        if path.is_file():
            return path
    raise FileNotFoundError(
        "Sonar export missing: add core-services/egov-workflow-v2/sonar-issues-export.json"
    )


ISSUES = json.loads(_issues_json_path().read_text())["issues"]


def remove_imports_for_s1128():
    by_file: dict[str, list[str]] = {}
    for i in ISSUES:
        if i["rule"] != "java:S1128":
            continue
        if not (
            i["file"].startswith("src/main")
            or i["file"] == "pom.xml"
        ):
            continue
        msg = i["message"]
        m = re.search(r"'([^']+)'", msg)
        if m:
            by_file.setdefault(i["file"], []).append(m.group(1))

    for rel, imports in by_file.items():
        path = MODULE / rel
        if not path.exists():
            continue
        lines = path.read_text().splitlines(keepends=True)
        out = []
        for line in lines:
            stripped = line.strip()
            skip = False
            for imp in imports:
                if imp in stripped and stripped.startswith("import "):
                    skip = True
                    break
            if not skip:
                out.append(line)
        path.write_text("".join(out))


def fix_jdbc_deprecation():
    repos = MODULE.glob("src/main/java/org/egov/wf/repository/**/*.java")
    for path in repos:
        text = path.read_text()
        new = text
        new = re.sub(
            r"jdbcTemplate\.query\(([^,]+),\s*([^,]+)\.toArray\(\),\s*([^)]+)\)",
            r"jdbcTemplate.query(\1, \3, \2.toArray())",
            new,
        )
        new = re.sub(
            r"jdbcTemplate\.queryForObject\(([^,]+),\s*([^,]+)\.toArray\(\),\s*([^)]+)\)",
            r"jdbcTemplate.queryForObject(\1, \3, \2.toArray())",
            new,
        )
        new = re.sub(
            r"jdbcTemplate\.queryForList\(([^,]+),\s*([^,]+)\.toArray\(\)\)",
            r"jdbcTemplate.queryForList(\1, \2.toArray())",
            new,
        )
        if new != text:
            path.write_text(new)


if __name__ == "__main__":
    remove_imports_for_s1128()
    fix_jdbc_deprecation()
    print("done")