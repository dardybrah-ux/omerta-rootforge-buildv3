#!/usr/bin/env python3
from __future__ import annotations

import gzip
import hashlib
import json
import lzma
import re
import shutil
import subprocess
import sys
import tarfile
import tempfile
import time
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app" / "src" / "main" / "assets" / "rootforge"
OUTDIR = ASSETS / "offline"
ARCHIVE = OUTDIR / "rootforge-termux-aarch64.rfpack"
COMPANION_DIR = ASSETS / "companions"

TERMUX_REPOS = (
    "https://packages.termux.dev/apt/termux-main",
    "https://termux.dev/packages",
)

INDEX_PATHS = (
    "dists/stable/main/binary-aarch64/Packages",
    "dists/stable/main/binary-aarch64/Packages.gz",
    "dists/stable/main/binary-aarch64/Packages.xz",
)

REQUESTED = [
    "termux-api", "android-tools", "usbutils", "libusb",
    "coreutils", "gawk", "grep", "sed", "which", "file", "jq",
    "curl", "wget", "git", "openssh", "rsync", "socat",
    "unzip", "zip", "p7zip", "tar", "gzip", "xz-utils",
    "lz4", "zstd", "brotli", "cpio",
    "python", "python-pip", "clang", "cmake", "make", "pkg-config",
    "autoconf", "automake", "libtool", "binutils", "dtc",
    "nano", "vim", "tree", "ripgrep", "procps", "htop", "strace",
    "gdb", "lldb",
    "openssl", "readline", "libzip", "zlib", "libcurl", "libxml2",
    "libsodium", "libplist", "libimobiledevice-glue",
    "libimobiledevice", "libusbmuxd",
    "aapt", "aapt2", "apksigner", "apktool", "jadx", "ffmpeg",
    "e2fsprogs", "dosfstools", "erofs-utils", "squashfs-tools",
    "parted", "util-linux",
    "nmap", "netcat-openbsd", "dnsutils", "whois", "tcpdump",
    "iproute2", "iputils", "traceroute",
    "scrcpy",
]

SOURCE_REPOS = {
    "mtk": "https://github.com/bkerler/mtkclient.git",
    "edl": "https://github.com/bkerler/edl.git",
    "Heimdall": "https://github.com/Benjamin-Dobell/Heimdall.git",
    "rkdeveloptool": "https://github.com/rockchip-linux/rkdeveloptool.git",
    "spreadtrum_flash": "https://github.com/ilyakurdyukov/spreadtrum_flash.git",
    "pyamlboot": "https://github.com/superna9999/pyamlboot.git",
    "irecovery": "https://github.com/libimobiledevice/libirecovery.git",
    "libirecovery-android-fd-seed": "https://github.com/libimobiledevice/libirecovery.git",
    "usbmuxd-android-fd-seed": "https://github.com/libimobiledevice/usbmuxd.git",
    "libplist-src": "https://github.com/libimobiledevice/libplist.git",
    "libimobiledevice-glue-src": "https://github.com/libimobiledevice/libimobiledevice-glue.git",
    "libusbmuxd-src": "https://github.com/libimobiledevice/libusbmuxd.git",
    "libimobiledevice-src": "https://github.com/libimobiledevice/libimobiledevice.git",
    "libtatsu-src": "https://github.com/libimobiledevice/libtatsu.git",
}

def log(msg: str) -> None:
    print(f"[offline-pack] {msg}", flush=True)

def fetch(url: str, dst: Path) -> None:
    dst.parent.mkdir(parents=True, exist_ok=True)
    req = urllib.request.Request(
        url,
        headers={"User-Agent": "OMERTA-ROOTFORGE-offline-builder/2.3.5"},
    )
    with urllib.request.urlopen(req, timeout=120) as r, dst.open("wb") as f:
        shutil.copyfileobj(r, f)

def load_termux_index(work: Path) -> tuple[str, str, str]:
    """
    Locate a usable official Termux aarch64 Packages index.

    Prefer the current uncompressed Packages format, while retaining
    gzip/xz compatibility and a second official Termux endpoint.
    """
    failures = []

    for repo in TERMUX_REPOS:
        for relative in INDEX_PATHS:
            url = f"{repo}/{relative}"
            dst = work / ("index-" + Path(relative).name)

            try:
                log(f"Trying Termux package index: {url}")
                fetch(url, dst)

                raw = dst.read_bytes()

                if relative.endswith(".xz"):
                    raw = lzma.decompress(raw)
                elif relative.endswith(".gz"):
                    raw = gzip.decompress(raw)

                text = raw.decode("utf-8", errors="replace")

                if "Package:" not in text or "Filename:" not in text:
                    raise RuntimeError(
                        "downloaded data is not a Debian Packages index"
                    )

                log(f"Using Termux package index: {url}")
                return repo, url, text

            except (
                urllib.error.HTTPError,
                urllib.error.URLError,
                OSError,
                EOFError,
                lzma.LZMAError,
                RuntimeError,
            ) as exc:
                failures.append(f"{url}: {exc}")
                log(f"Index unavailable: {url} ({exc})")

    raise RuntimeError(
        "Unable to obtain a usable official Termux aarch64 package "
        "index:\n" + "\n".join(failures)
    )


def fetch_termux_package(
    filename: str,
    preferred_repo: str,
    dst: Path,
) -> str:
    """
    Download a Termux .deb using the index repository first, then the
    other official repository as a fallback.
    """
    repos = [preferred_repo] + [
        repo for repo in TERMUX_REPOS if repo != preferred_repo
    ]

    failures = []

    for repo in repos:
        url = f"{repo}/{filename.lstrip('/')}"

        try:
            fetch(url, dst)
            return url
        except (
            urllib.error.HTTPError,
            urllib.error.URLError,
            OSError,
        ) as exc:
            failures.append(f"{url}: {exc}")
            log(f"Package endpoint unavailable: {url} ({exc})")

    raise RuntimeError(
        f"Unable to download Termux package {filename}:\n"
        + "\n".join(failures)
    )


def parse_control(text: str):
    entries = []
    current = {}
    key = None
    for line in text.splitlines():
        if not line.strip():
            if current:
                entries.append(current)
            current = {}
            key = None
            continue
        if line[0].isspace() and key:
            current[key] = current[key] + " " + line.strip()
            continue
        if ":" not in line:
            continue
        key, value = line.split(":", 1)
        key = key.strip()
        current[key] = value.strip()
    if current:
        entries.append(current)
    return entries

_dep_name_re = re.compile(r"^\s*([A-Za-z0-9.+-]+)")

def dep_alternatives(field: str):
    for group in field.split(","):
        alts = []
        for alt in group.split("|"):
            m = _dep_name_re.match(alt)
            if m:
                alts.append(m.group(1))
        if alts:
            yield alts

def clone_shallow(url: str, dst: Path) -> bool:
    try:
        subprocess.run(
            ["git", "clone", "--depth=1", "--filter=blob:none", url, str(dst)],
            check=True,
            stdout=subprocess.DEVNULL,
        )
        return True
    except subprocess.CalledProcessError:
        log(f"WARN source clone failed: {url}")
        return False

def pip_download_sources(requirements: Path, pipdir: Path) -> None:
    if not requirements.exists():
        return
    filtered = pipdir / (requirements.parent.name + "-requirements.txt")
    lines = []
    for raw in requirements.read_text(errors="ignore").splitlines():
        s = raw.strip()
        if not s or s.startswith("#"):
            continue
        if re.match(r"(?i)^keystone-engine([<=> ].*)?$", s):
            continue
        lines.append(raw)
    filtered.write_text("\n".join(lines) + "\n")
    if not lines:
        return
    cmd = [
        sys.executable, "-m", "pip", "download",
        "--dest", str(pipdir),
        "--no-binary=:all:",
        "-r", str(filtered),
    ]
    log("Downloading Python source distributions for " + requirements.parent.name)
    subprocess.run(cmd, check=False)

def download_latest_github_apk(
    repo: str,
    dst: Path,
    preferred_terms: tuple[str, ...] = (),
) -> None:
    api = f"https://api.github.com/repos/{repo}/releases/latest"
    req = urllib.request.Request(
        api,
        headers={
            "User-Agent": "OMERTA-ROOTFORGE-offline-builder/2.3.5",
            "Accept": "application/vnd.github+json",
        },
    )
    with urllib.request.urlopen(req, timeout=120) as r:
        release = json.load(r)

    candidates = [
        a for a in release.get("assets", [])
        if str(a.get("name", "")).lower().endswith(".apk")
    ]
    if not candidates:
        raise RuntimeError(f"No APK release asset found for {repo}")

    def score(asset):
        name = str(asset.get("name", "")).lower()
        value = 0
        for i, term in enumerate(preferred_terms):
            if term.lower() in name:
                value += 100 - i
        if "universal" in name:
            value += 20
        if "apt-android-7" in name:
            value += 30
        return value

    asset = max(candidates, key=score)
    url = asset.get("browser_download_url")
    if not url:
        raise RuntimeError(f"Missing browser_download_url for {repo}")
    log(f"Downloading companion APK {repo}: {asset.get('name')}")
    fetch(str(url), dst)


def main() -> int:
    OUTDIR.mkdir(parents=True, exist_ok=True)
    COMPANION_DIR.mkdir(parents=True, exist_ok=True)

    # Keep official GitHub-distribution Termux companion APKs inside ROOTFORGE
    # so a reinstall does not require another Internet download. Android still
    # requires user confirmation before installing an APK.
    download_latest_github_apk(
        "termux/termux-app",
        COMPANION_DIR / "termux.apk",
        ("apt-android-7", "github", "universal"),
    )
    download_latest_github_apk(
        "termux/termux-api",
        COMPANION_DIR / "termux-api.apk",
        ("github", "universal"),
    )
    if ARCHIVE.exists():
        ARCHIVE.unlink()

    with tempfile.TemporaryDirectory(prefix="rootforge-offline-") as td:
        work = Path(td)
        pack = work / "rootforge-offline"
        debs = pack / "debs"
        src = pack / "src"
        pipdir = pack / "pip"
        scripts = pack / "scripts"
        companions = pack / "companions"
        debs.mkdir(parents=True)
        src.mkdir(parents=True)
        pipdir.mkdir(parents=True)
        scripts.mkdir(parents=True)
        companions.mkdir(parents=True)
        for apk in sorted(COMPANION_DIR.glob("*.apk")):
            shutil.copy2(apk, companions / apk.name)

        log("Downloading Termux aarch64 package index")
        package_repo, package_index, text = load_termux_index(work)
        entries = parse_control(text)

        by_name = {}
        provides = {}
        for e in entries:
            name = e.get("Package")
            if not name:
                continue
            by_name[name] = e
            for p in e.get("Provides", "").split(","):
                p = p.strip().split(" ", 1)[0]
                if p:
                    provides.setdefault(p, name)

        resolved = {}
        missing = set()
        queue = list(REQUESTED)
        while queue:
            name = queue.pop(0)
            if name in resolved:
                continue
            actual = name
            e = by_name.get(actual)
            if e is None and name in provides:
                actual = provides[name]
                e = by_name.get(actual)
            if e is None:
                missing.add(name)
                continue
            if actual in resolved:
                continue
            resolved[actual] = e
            for field in ("Pre-Depends", "Depends"):
                for alts in dep_alternatives(e.get(field, "")):
                    chosen = next((a for a in alts if a in by_name), None)
                    if chosen is None:
                        chosen = next(
                            (provides[a] for a in alts if a in provides),
                            None,
                        )
                    if chosen and chosen not in resolved:
                        queue.append(chosen)

        log(f"Resolved {len(resolved)} Termux packages")
        if missing:
            log(
                "Package names unavailable in current main repo: "
                + ", ".join(sorted(missing))
            )

        package_manifest = []
        for name in sorted(resolved):
            e = resolved[name]
            filename = e.get("Filename")
            if not filename:
                log(f"WARN no Filename for {name}")
                continue
            dst = debs / Path(filename).name
            log(f"Downloading {name}")
            url = fetch_termux_package(
                filename,
                package_repo,
                dst,
            )
            expected = e.get("SHA256", "").lower()
            if expected:
                actual = hashlib.sha256(dst.read_bytes()).hexdigest()
                if actual != expected:
                    raise RuntimeError(f"SHA256 mismatch for {name}")
            package_manifest.append(
                {
                    "package": name,
                    "version": e.get("Version", ""),
                    "filename": dst.name,
                    "sha256": expected,
                }
            )

        log("Cloning vendor sources into the embedded pack")
        for name, url in SOURCE_REPOS.items():
            clone_shallow(url, src / name)

        pip_download_sources(src / "mtk" / "requirements.txt", pipdir)
        pip_download_sources(src / "edl" / "requirements.txt", pipdir)

        common = pipdir / "rootforge-common-requirements.txt"
        common.write_text(
            "\n".join(
                [
                    "pyusb",
                    "pyserial",
                    "colorama",
                    "packaging",
                    "pycryptodome",
                    "pynacl",
                    "requests",
                    "docopt",
                ]
            )
            + "\n"
        )
        subprocess.run(
            [
                sys.executable,
                "-m",
                "pip",
                "download",
                "--dest",
                str(pipdir),
                "--no-binary=:all:",
                "-r",
                str(common),
            ],
            check=False,
        )

        for sh in sorted(ASSETS.glob("*.sh")):
            shutil.copy2(sh, scripts / sh.name)

        manifest = {
            "rootforge_version": "2.3.5",
            "arch": "aarch64",
            "created_epoch": int(time.time()),
            "termux_repo": package_repo,
            "termux_index": package_index,
            "requested_packages": REQUESTED,
            "missing_requested_packages": sorted(missing),
            "resolved_packages": package_manifest,
            "source_repositories": SOURCE_REPOS,
            "vpn_included": False,
        }
        (pack / "manifest.json").write_text(
            json.dumps(manifest, indent=2) + "\n"
        )

        log("Creating embedded toolpack archive")
        with tarfile.open(ARCHIVE, "w:gz", compresslevel=6) as tf:
            tf.add(pack, arcname="rootforge-offline")

    digest = hashlib.sha256(ARCHIVE.read_bytes()).hexdigest()
    (OUTDIR / "rootforge-termux-aarch64.rfpack.sha256").write_text(
        f"{digest}  {ARCHIVE.name}\n"
    )
    log(
        f"READY {ARCHIVE} "
        f"({ARCHIVE.stat().st_size / 1024 / 1024:.1f} MiB)"
    )
    log(f"SHA256 {digest}")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
