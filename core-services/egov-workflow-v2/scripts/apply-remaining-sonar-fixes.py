#!/usr/bin/env python3
"""Strip codegen @Generated comment lines from main Java sources."""
import re
from pathlib import Path
MAIN = Path(__file__).resolve().parents[1] / "src/main/java"
GEN = re.compile(r"^\s*//@javax\.annotation\.Generated\(.*\)\s*\n", re.M)
for path in MAIN.rglob("*.java"):
    text = path.read_text()
    new = GEN.sub("", text)
    if new != text:
        path.write_text(new)
print("done")
