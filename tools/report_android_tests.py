"""Report failing JVM test names and exception types without exposing test data."""
from pathlib import Path
import re
from xml.etree import ElementTree


def identifier(value):
    return re.sub(r"[^a-zA-Z0-9_.$-]", "_", value or "unknown")[:200]


def report(directory):
    for path in sorted(directory.glob("TEST-*.xml")):
        for case in ElementTree.parse(path).iter("testcase"):
            for failure in case:
                if failure.tag in {"failure", "error"}:
                    name = identifier(case.get("classname")) + "." + identifier(case.get("name"))
                    print(f"::error::{name} failed with {identifier(failure.get('type'))}")

    log = Path("android-build.log")
    if not log.is_file():
        return
    # Dependency resolution and compile failures may occur before any XML is written.
    seen = set()
    for line in log.read_text(encoding="utf-8", errors="replace").splitlines():
        match = re.search(r"Execution failed for task '(:[\w:.-]+)'", line)
        if match and match[1] not in seen:
            seen.add(match[1])
            print(f"::error::Gradle failed at {match[1]}. See android-diagnostics.")
        missing = re.search(r"Could not (?:find|resolve) ([\w.-]+:[\w.-]+:[\w.-]+)", line)
        if missing and missing[1] not in seen:
            seen.add(missing[1])
            print(f"::error::Unable to resolve {missing[1]}")


if __name__ == "__main__":
    report(Path("app/build/test-results/testDebugUnitTest"))
