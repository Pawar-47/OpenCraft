#!/usr/bin/env python3
"""Extract the GLSL sources from the Java renderers and validate them.

The shaders are Java string constants, so they are only checked when the APK runs on a
device. This pulls them out, writes them as GLSL ES 1.00 files and, when glslangValidator is
installed, compiles them, so an undeclared variable or a bad precision qualifier fails the push
instead of the app.
"""

import pathlib
import re
import shutil
import subprocess
import sys

ROOT = pathlib.Path("app/src/main/java/dev/opencraft/render")
FILES = ["ShaderProgram.java", "SkyRenderer.java", "HudRenderer.java"]
OUT = pathlib.Path("build-shaders")
LITERAL = re.compile(r'"((?:[^"\\]|\\.)*)"')


def statement_body(text, start):
    """The Java expression from a '=' to the statement's ';', ignoring ';' inside literals."""
    in_string = False
    escaped = False
    index = start
    while index < len(text):
        character = text[index]
        if in_string:
            if escaped:
                escaped = False
            elif character == "\\":
                escaped = True
            elif character == '"':
                in_string = False
        elif character == '"':
            in_string = True
        elif character == ";":
            return text[start:index]
        index += 1
    return ""


def sources(text):
    """Returns the concatenated GLSL source of each *_SOURCE constant in a Java file."""
    result = {}
    for name in ("VERTEX_SOURCE", "FRAGMENT_SOURCE"):
        start = text.find("String " + name)
        if start < 0:
            continue
        equals = text.find("=", start)
        if equals < 0:
            continue
        body = statement_body(text, equals + 1)
        parts = LITERAL.findall(body)
        if not parts:
            continue
        result[name] = "".join(
            bytes(part, "utf-8").decode("unicode_escape") for part in parts)
    return result


def main():
    OUT.mkdir(exist_ok=True)
    validator = shutil.which("glslangValidator")
    extracted = 0
    failures = 0

    for name in FILES:
        path = ROOT / name
        if not path.is_file():
            print("missing renderer source: %s" % path)
            failures += 1
            continue
        for key, source in sources(path.read_text(encoding="utf-8")).items():
            stage = "vert" if key.startswith("VERTEX") else "frag"
            target = OUT / (path.stem + "." + stage)
            target.write_text("#version 100\n" + source, encoding="utf-8")
            extracted += 1
            if validator is None:
                continue
            result = subprocess.run([validator, "-S", stage, str(target)],
                                    capture_output=True, text=True)
            if result.returncode != 0:
                failures += 1
                print("INVALID %s" % target)
                print(result.stdout)
                print(result.stderr)
            else:
                print("valid   %s" % target)

    expected = len(FILES) * 2
    if extracted != expected:
        print("expected %d shader sources, extracted %d" % (expected, extracted))
        failures += 1

    if validator is None:
        print("%d shaders extracted; glslangValidator is not installed so they were not "
              "compiled" % extracted)
    elif failures == 0:
        print("%d shaders extracted and all compiled" % extracted)
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
