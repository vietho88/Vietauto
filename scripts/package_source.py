"""Package the corresponding source, keeping build caches and signing keys out."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import re

root = Path(__file__).resolve().parent.parent
version = re.search(r'versionName = "([0-9.]+(?:-beta[0-9]+)?)(?:-vf6)?"', (root / "VietAuto/app/build.gradle.kts").read_text()).group(1)
destination = root / "dist" / f"VietAuto-{version}-source.zip"
destination.parent.mkdir(exist_ok=True)
excluded = {"build", ".gradle", ".git", ".idea", ".kotlin", ".cxx", ".externalNativeBuild", "__pycache__"}
files = [p for p in (root / "VietAuto").rglob("*")
         if p.is_file() and not excluded.intersection(p.relative_to(root / "VietAuto").parts)
         and p.name != "local.properties" and p.suffix not in {".jks", ".keystore", ".log", ".hprof"}]
files.extend((root / "scripts").glob("*.ps1"))
files.extend((root / ".github" / "workflows").glob("*.yml"))
files.extend((root / "scripts").glob("*.py"))
files.append(root / "update.json")
files.append(root / "README.md")
files.append(root / ".gitignore")
files.append(root / "LICENSE")
files.extend((root / "docs").glob("*.md"))
files.extend((root / "docs" / "images").glob("*.png"))
with ZipFile(destination, "w", ZIP_DEFLATED) as archive:
    for path in sorted(set(files)):
        data = path.read_bytes()
        # Match the repository's LF text, including when packaging on Windows.
        if path.suffix in {".kt", ".kts", ".xml", ".md", ".txt", ".bat", ".ps1", ".py", ".yml", ".properties", ".json", ".proto", ".aidl", ".sh"}:
            data = data.replace(b"\r\n", b"\n")
        archive.writestr(path.relative_to(root).as_posix(), data)
print(f"{destination}: {len(files)} source/document files")
