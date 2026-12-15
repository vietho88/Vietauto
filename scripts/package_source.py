"""Package the corresponding source, keeping build caches and signing keys out."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED

root = Path(__file__).resolve().parent.parent
destination = root / "dist" / "VietAuto-VF6-0.2.0-source.zip"
destination.parent.mkdir(exist_ok=True)
excluded = {"build", ".gradle", ".git", ".idea", "__pycache__"}
files = [p for p in (root / "VietAuto").rglob("*")
         if p.is_file() and not excluded.intersection(p.relative_to(root / "VietAuto").parts)
         and p.name != "local.properties" and p.suffix not in {".jks", ".keystore"}]
files.extend((root / "scripts").glob("*.ps1"))
files.extend((root / ".github" / "workflows").glob("*.yml"))
files.append(Path(__file__).resolve())
files.append(root / "README.md")
files.append(root / ".gitignore")
files.append(root / "LICENSE")
files.extend((root / "docs").glob("*.md"))
with ZipFile(destination, "w", ZIP_DEFLATED) as archive:
    for path in sorted(set(files)):
        archive.write(path, path.relative_to(root))
print(f"{destination}: {len(files)} source/document files")
