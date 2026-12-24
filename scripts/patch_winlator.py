#!/usr/bin/env python3
"""Patch Winlator Java sources for AGP 8 library resource IDs."""
from pathlib import Path
import re
import sys

ROOT = Path("vendor/winlator-app/app/src/main")
if not ROOT.is_dir():
    raise SystemExit("Winlator submodule source directory is missing")

def skip_quoted(src, i):
    quote = src[i]
    i += 1
    while i < len(src):
        if src[i] == "\\\\":
            i += 2
        elif src[i] == quote:
            return i + 1
        else:
            i += 1
    return i

def matching_brace(src, start):
    depth = 0
    i = start
    state = "code"
    while i < len(src):
        c = src[i]
        n = src[i + 1] if i + 1 < len(src) else ""
        if state == "line":
            if c == "\\n": state = "code"
            i += 1; continue
        if state == "block":
            if c == "*" and n == "/": state = "code"; i += 2
            else: i += 1
            continue
        if state == "string" or state == "char":
            q = '"' if state == "string" else "'"
            if c == "\\\\": i += 2; continue
            if c == q: state = "code"
            i += 1; continue
        if c == "/" and n == "/": state = "line"; i += 2; continue
        if c == "/" and n == "*": state = "block"; i += 2; continue
        if c == '"': state = "string"; i += 1; continue
        if c == "'": state = "char"; i += 1; continue
        if c == "{":
            depth += 1
        elif c == "}":
            depth -= 1
            if depth == 0: return i
        i += 1
    raise ValueError("Unclosed Java block")

def find_switches(src):
    found = []
    pat = re.compile(r"\\bswitch\\s*\\(")
    pos = 0
    while True:
        m = pat.search(src, pos)
        if not m: break
        p = m.end()
        depth = 1
        state = "code"
        while p < len(src) and depth:
            c = src[p]
            n = src[p + 1] if p + 1 < len(src) else ""
            if state in ("string", "char"):
                q = '"' if state == "string" else "'"
                if c == "\\\\": p += 2; continue
                if c == q: state = "code"
                p += 1; continue
            if state == "line":
                if c == "\\n": state = "code"
                p += 1; continue
            if state == "block":
                if c == "*" and n == "/": state = "code"; p += 2
                else: p += 1
                continue
            if c == "/" and n == "/": state = "line"; p += 2; continue
            if c == "/" and n == "*": state = "block"; p += 2; continue
            if c == '"': state = "string"; p += 1; continue
            if c == "'": state = "char"; p += 1; continue
            if c == "(": depth += 1
            elif c == ")": depth -= 1
            p += 1
        if depth: raise ValueError("Unclosed switch expression")
        expr = src[m.end():p-1].strip()
        b = p
        while b < len(src) and src[b].isspace(): b += 1
        if b >= len(src) or src[b] != "{":
            pos = p; continue
        end = matching_brace(src, b)
        body = src[b+1:end]
        if re.search(r"(?m)^\\s*case\\s+R\\.id\\.[A-Za-z0-9_]+\\s*:", body):
            found.append((m.start(), end+1, expr, body))
        pos = end + 1
    return found

def top_level_labels(body):
    labels = []
    depth = 0
    state = "code"
    block_comment = False
    lines = body.splitlines(True)
    offset = 0
    for line in lines:
        if depth == 0:
            m = re.match(r"^[ \\t]*(case\\s+([^:\\n]+)|default)\\s*:\\s*(?:\\n)?$", line)
            if m:
                labels.append((offset, offset + len(line), m.group(2).strip() if m.group(2) else None))
        i = 0
        while i < len(line):
            c = line[i]
            n = line[i+1] if i+1 < len(line) else ""
            if state == "line":
                if c == "\\n": state = "code"
                i += 1; continue
            if state == "block":
                if c == "*" and n == "/": state = "code"; i += 2
                else: i += 1
                continue
            if state in ("string", "char"):
                q = '"' if state == "string" else "'"
                if c == "\\\\": i += 2; continue
                if c == q: state = "code"
                i += 1; continue
            if c == "/" and n == "/": state = "line"; i += 2; continue
            if c == "/" and n == "*": state = "block"; i += 2; continue
            if c == '"': state = "string"; i += 1; continue
            if c == "'": state = "char"; i += 1; continue
            if c == "{": depth += 1
            elif c == "}": depth -= 1
            i += 1
        offset += len(line)
    return labels

def remove_switch_breaks(body):
    out = []
    depth = 0
    state = "code"
    for line in body.splitlines(True):
        if depth == 0 and re.match(r"^[ \\t]*break\\s*;\\s*(?://.*)?$", line):
            continue
        out.append(line)
        i = 0
        while i < len(line):
            c = line[i]
            n = line[i+1] if i+1 < len(line) else ""
            if state == "line":
                if c == "\\n": state = "code"
                i += 1; continue
            if state == "block":
                if c == "*" and n == "/": state = "code"; i += 2
                else: i += 1
                continue
            if state in ("string", "char"):
                q = '"' if state == "string" else "'"
                if c == "\\\\": i += 2; continue
                if c == q: state = "code"
                i += 1; continue
            if c == "/" and n == "/": state = "line"; i += 2; continue
            if c == "/" and n == "*": state = "block"; i += 2; continue
            if c == '"': state = "string"; i += 1; continue
            if c == "'": state = "char"; i += 1; continue
            if c == "{": depth += 1
            elif c == "}": depth -= 1
            i += 1
    return "".join(out)

def transform_switch(expr, body, serial):
    labels = top_level_labels(body)
    if not labels:
        raise ValueError("Resource switch has no top-level labels")
    groups = []
    for idx, (start, end, label) in enumerate(labels):
        nxt = labels[idx+1][0] if idx+1 < len(labels) else len(body)
        segment = body[end:nxt]
        if groups and not groups[-1]["body"].strip():
            groups[-1]["labels"].append(label)
            groups[-1]["body"] = segment
        else:
            groups.append({"labels": [label], "body": segment})
    name = f"__winlatorResourceId{serial}"
    out = [ "{\\n", f"    final int {name} = {expr};\\n" ]
    first = True
    for group in groups:
        conds = [f"{name} == {x}" for x in group["labels"] if x]
        cleaned = remove_switch_breaks(group["body"])
        if conds:
            out.append(("    if (" if first else "    else if (") + " || ".join(conds) + ") {\\n")
            first = False
        else:
            out.append("    else {\\n")
            first = False
        out.append(cleaned)
        out.append("    }\\n")
    out.append("}")
    return "".join(out)

changed = 0
serial = 0
for path in ROOT.rglob("*.java"):
    src = path.read_text(encoding="utf-8")
    switches = find_switches(src)
    for start, end, expr, body in reversed(switches):
        serial += 1
        replacement = transform_switch(expr, body, serial)
        src = src[:start] + replacement + src[end:]
        changed += 1
    if switches:
        path.write_text(src, encoding="utf-8", newline="")

attrs = ROOT / "res/values/attrs.xml"
xml = attrs.read_text(encoding="utf-8")
for name in ("colorPrimarySurface", "colorAccent", "colorError"):
    if not re.search(r'<attr\\s+name=["\\']' + name + r'["\\']', xml):
        xml = xml.replace("</resources>", f'    <attr name="{name}" format="color" />\\n</resources>')
attrs.write_text(xml, encoding="utf-8")

if changed < 8:
    raise SystemExit(f"Expected to patch at least 8 resource-ID switches; patched {changed}")
print(f"Patched {changed} Winlator resource-ID switch statements and declared missing theme attributes.")
