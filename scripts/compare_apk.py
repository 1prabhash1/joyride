"""Compare uncompressed entries of the published Workspace APK and a local unsigned build."""

from argparse import ArgumentParser
from hashlib import sha256
from pathlib import Path
from zipfile import ZipFile

RELEASE_SHA256 = "01656ecc1929696ddd53040e152ecf2e893ac1c4c44cbe1c5d7b9bba54f4734a"
SIGNATURE = {"META-INF/MANIFEST.MF", "META-INF/WORKSPAC.RSA", "META-INF/WORKSPAC.SF"}
REVISION = "META-INF/version-control-info.textproto"


def entries(archive):
    names = set(archive.namelist())
    if len(names) != len(archive.namelist()):
        raise SystemExit(f"Duplicate entries in {archive.filename}")
    return names


def main():
    parser = ArgumentParser(description=__doc__)
    parser.add_argument("release", type=Path)
    parser.add_argument("unsigned", type=Path)
    args = parser.parse_args()
    if sha256(args.release.read_bytes()).hexdigest() != RELEASE_SHA256:
        raise SystemExit("Unexpected release SHA-256. Expected v0.1.24-workspace.1.")
    with ZipFile(args.release) as release, ZipFile(args.unsigned) as local:
        expected = entries(release) - SIGNATURE - {REVISION}
        actual = entries(local) - {REVISION}
        if actual != expected:
            raise SystemExit(f"Different entries: {sorted(actual ^ expected)}")
        for archive in (release, local):
            if REVISION in archive.namelist():
                print(archive.filename, archive.read(REVISION).decode().strip())
        changed = sorted(n for n in expected if release.read(n) != local.read(n))
        if changed:
            raise SystemExit(f"Different contents: {changed}")
        print(f"Matched {len(expected)} entries. Excluded signing and Git metadata.")


if __name__ == "__main__":
    main()
