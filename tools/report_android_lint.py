"""Annotate Android Lint release blockers on the GitHub check that ran Gradle."""
import sys
from pathlib import Path
from xml.etree import ElementTree


def escape(text):
    return text.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")


def report(path):
    if not path.is_file():
        print("No lint XML report at", path)
        return
    root = Path.cwd().resolve()
    for issue in ElementTree.parse(path).iter("issue"):
        if issue.get("severity") not in {"Fatal", "Error"}:
            continue
        location = issue.find("location")
        fields = []
        if location is not None and location.get("file"):
            file = Path(location.get("file")).resolve()
            if file.is_relative_to(root):
                relative = escape(file.relative_to(root).as_posix())
                fields.append("file=" + relative.replace(",", "%2C").replace(":", "%3A"))
                line = location.get("line", "")
                if line.isdigit() and int(line) > 0:
                    fields.append("line=" + line)
        prefix = " " + ",".join(fields) if fields else ""
        message = f"[{issue.get('id')}] {issue.get('message', '')}"
        print(f"::error{prefix}::{escape(message)}")


if __name__ == "__main__":
    report(Path(sys.argv[1]))
