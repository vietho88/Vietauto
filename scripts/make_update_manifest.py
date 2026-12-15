"""Create the public update feed from the exact APK being published (no API token)."""
import argparse
import hashlib
import json
import re
from pathlib import Path

parser = argparse.ArgumentParser()
parser.add_argument("apk", type=Path)
parser.add_argument("version")
parser.add_argument("notes", type=Path)
parser.add_argument("output", type=Path)
args = parser.parse_args()
assert re.fullmatch(r"[0-9]+\.[0-9]+\.[0-9]+", args.version), "Invalid version"
assert args.apk.name == f"VietAuto-VF6-{args.version}.apk", "Unexpected asset name"
data = args.apk.read_bytes()
assert 0 < len(data) <= 250 * 1024 * 1024, "Invalid APK size"
base = "https://github.com/vietho88/Vietauto/releases"
manifest = dict(version=args.version, page=f"{base}/tag/v{args.version}",
                notes=args.notes.read_text(encoding="utf-8")[:20000],
                apk=f"{base}/download/v{args.version}/{args.apk.name}",
                name=args.apk.name, size=len(data), sha256=hashlib.sha256(data).hexdigest())
args.output.write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
print(f"Update feed written: {args.output}")
