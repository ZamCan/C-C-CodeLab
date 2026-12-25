"""Build and check a portable x64 package using a pinned Electron runtime."""
import argparse
import hashlib
import io
import json
import os
from pathlib import Path
import shutil
import stat
import sys
import tarfile
import urllib.request
import zipfile

ROOT = Path(__file__).resolve().parent
BUILD = ROOT / "build"
RUNTIME = "45.8.2"
CHECKSUMS = {
    "win32": "995589212d0daceb6e37e828dcc565765c343aba9bf2b7acbc4f912c8b1be3b3",
    "linux": "fac4e412c83c71d4fe78c098aba46486db84e76e7511bce28dfe914ee2c737a3",
}
PAYLOAD = "compiler/clang22-noeh.gz"


def digest(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def electron(platform):
    name = f"electron-v{RUNTIME}-{platform}-x64.zip"
    cache = Path(os.getenv("ELECTRON_ZIP_DIR") or BUILD / "runtime")
    archive = cache / name
    if not archive.exists():
        if os.getenv("ELECTRON_ZIP_DIR"):
            raise FileNotFoundError(archive)
        cache.mkdir(parents=True, exist_ok=True)
        url = f"https://github.com/electron/electron/releases/download/v{RUNTIME}/{name}"
        temp = archive.with_suffix(".part")
        with urllib.request.urlopen(url, timeout=180) as response, temp.open("wb") as dest:
            shutil.copyfileobj(response, dest)
        if digest(temp) != CHECKSUMS[platform]:
            raise ValueError(f"Wrong SHA-256 for {name}")
        temp.replace(archive)
    elif digest(archive) != CHECKSUMS[platform]:
        raise ValueError(f"Wrong SHA-256 for {archive}")
    return archive


def package(platform):
    app = BUILD / "app"
    meta = json.loads((app / "package.json").read_text(encoding="utf-8"))
    brand = meta["productName"]
    windows = platform == "win32"
    executable = brand + (".exe" if windows else "")
    system = "windows" if windows else "linux"
    prefix = f"{brand}-{meta['version']}-{system}-x64"
    dest = BUILD / "packages"
    dest.mkdir(parents=True, exist_ok=True)
    output = dest / (prefix + (".zip" if windows else ".tar.gz"))
    temp = output.with_suffix(".tmp")
    runtime = electron(platform)
    required = {executable, "resources/app/main.cjs", "resources/app/ui/index.html",
                "resources/app/ui/" + PAYLOAD, "LICENSE", "LICENSES.chromium.html"}

    def put(name, stream, size, runnable=False):
        name = prefix + "/" + name
        if windows:
            with archive.open(name, "w") as writer:
                shutil.copyfileobj(stream, writer, 1024 * 1024)
        else:
            entry = tarfile.TarInfo(name)
            entry.mode = 0o755 if runnable else 0o644
            entry.size = size
            archive.addfile(entry, stream)

    with zipfile.ZipFile(runtime) as source, (
        zipfile.ZipFile(temp, "w", zipfile.ZIP_DEFLATED, compresslevel=1)
        if windows else tarfile.open(temp, "w:gz", compresslevel=1)
    ) as archive:
        for info in source.infolist():
            name = info.filename
            if info.is_dir() or name == "resources/default_app.asar":
                continue
            if name in ("electron.exe", "electron"):
                name = executable
            mode = info.external_attr >> 16
            if stat.S_ISLNK(mode):
                raise ValueError("Unexpected runtime symlink")
            with source.open(info) as stream:
                put(name, stream, info.file_size, mode & 0o111 or
                    name in (executable, "chrome-sandbox", "chrome_crashpad_handler"))
        for file in sorted(app.rglob("*")):
            if file.is_file():
                with file.open("rb") as stream:
                    put("resources/app/" + file.relative_to(app).as_posix(), stream, file.stat().st_size)
        intro = (f"{brand} {meta['version']} | Unsigned test build\n"
                 f"Extract the entire archive and open {executable}. Keep sandboxing enabled.\n"
                 "Test C and C++ offline. Drafts remain in this user profile. Save copies before migrating.\n").encode()
        put("START-HERE.txt", io.BytesIO(intro), len(intro))

    # Extract the actual archive into a fresh folder for the GUI smoke test.
    target = BUILD / "extracted" / prefix
    if target.exists():
        shutil.rmtree(target)
    with (zipfile.ZipFile(temp) if windows else tarfile.open(temp)) as archive:
        names = archive.namelist() if windows else archive.getnames()
        missing = {prefix + "/" + name for name in required} - set(names)
        if missing:
            raise ValueError(f"Missing files: {missing}")
        if windows:
            archive.extractall(target.parent)
        else:
            if not archive.getmember(prefix + "/" + executable).mode & 0o111:
                raise ValueError("Missing executable bit")
            archive.extractall(target.parent, filter="data")
    for file in app.rglob("*"):
        if file.is_file() and digest(file) != digest(target / "resources/app" / file.relative_to(app)):
            raise ValueError(f"Changed packaged file: {file}")
    temp.replace(output)
    (dest / (output.name + ".sha256")).write_text(f"{digest(output)}  {output.name}\n", encoding="ascii")
    print("Verified", output.name)


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--platform", choices=CHECKSUMS, default=sys.platform)
    args = parser.parse_args()
    if args.platform not in CHECKSUMS:
        parser.error("Choose --platform win32 or --platform linux")
    package(args.platform)
