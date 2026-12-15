"""Translate the app's public resource strings, preserving Android formatting tokens.

Translation responses and the English review catalog are local build artifacts only.
Existing reviewed Vietnamese entries take precedence.
"""
from pathlib import Path
from concurrent.futures import ThreadPoolExecutor, as_completed
import copy, json, re, sys, time
import urllib.error, urllib.parse, urllib.request
import xml.etree.ElementTree as ET

sys.stdout.reconfigure(encoding="utf-8")
ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "VietAuto/app/src/main/res"
CACHE = ROOT / ".toolchain/vi-translations.json"
cache = json.loads(CACHE.read_text(encoding="utf-8")) if CACHE.exists() else {}
TOKEN = re.compile(r"%(?:\d+\$)?[-#+ 0,(]*\d*(?:\.\d+)?[a-zA-Z%]|\\[nrt'\"\\]|https?://[^\s]+|@[a-z]+/[\w.]+|\b[A-Z][A-Z0-9_]{3,}\b")
MARKER = re.compile(r"__\s*VASTR\s*(\d+)\s*__", re.I)
items = []
documents = []

for path in sorted((RES / "values").glob("strings*.xml")):
    root = ET.parse(path).getroot()
    vi_path = RES / "values-vi" / path.name
    vi = {e.attrib["name"]: e for e in ET.parse(vi_path).getroot()} if vi_path.exists() else {}
    for entry in root:
        if entry.tag not in {"string", "plurals", "string-array"}: continue
        name = entry.attrib["name"]
        if name in vi:
            existing = copy.deepcopy(vi[name])
            for node in existing.iter():
                if node.text: node.text = node.text.replace("AARE", "VietAuto")
            entry.clear(); entry.tag = existing.tag; entry.attrib.update(existing.attrib)
            entry.text = existing.text
            for child in existing: entry.append(copy.deepcopy(child))
            continue
        for node in ([entry] if entry.tag == "string" else list(entry)):
            text = (node.text or "").replace("AARE", "VietAuto").replace("\\'", "'").replace('\\"', '"')
            node.text = text
            if not text or entry.attrib.get("translatable") == "false": continue
            # Existing VietAuto feature resources are already Vietnamese.
            if path.name in {"strings_workspace.xml", "strings_app_update.xml", "strings_debug_automation.xml"}: continue
            if not re.search(r"[A-Za-z]{2,}", text): continue
            key = str(len(items))
            tokens = []
            def protect(match):
                tokens.append(match.group())
                return f"XPLACEHOLDER{len(tokens)-1}X"
            prepared = TOKEN.sub(protect, text)
            items.append({"id": key, "node": node, "name": name, "english": text, "prepared": prepared, "tokens": tokens})
    documents.append((path, root))

pending = [item for item in items if item["english"] not in cache]
batches = []
current = []
size = 0
for item in pending:
    line = f'__VASTR{item["id"]}__ {item["prepared"]}\n'
    if current and size + len(line) > 2400:
        batches.append(current); current = []; size = 0
    current.append(item); size += len(line)
if current: batches.append(current)

def translate(batch):
    source = "\n".join(f'__VASTR{item["id"]}__ {item["prepared"]}' for item in batch)
    url = "https://translate.googleapis.com/translate_a/single?" + urllib.parse.urlencode({"client": "gtx", "sl": "en", "tl": "vi", "dt": "t", "q": source})
    for attempt in range(3):
        try:
            with urllib.request.urlopen(url, timeout=40) as response: data = json.load(response)
            translated = "".join(part[0] for part in data[0] if part[0])
            matches = list(MARKER.finditer(translated))
            parts = {match.group(1): translated[match.end():matches[i+1].start() if i+1 < len(matches) else len(translated)].strip()
                     for i, match in enumerate(matches)}
            result = {}
            for item in batch:
                text = parts[item["id"]]
                for i, token in enumerate(item["tokens"]):
                    pattern = re.compile(rf"X\s*PLACEHOLDER\s*{i}\s*X", re.I)
                    if not pattern.search(text): raise ValueError(f'Missing formatting token: {item["name"]}')
                    text = pattern.sub(lambda _: token, text)
                if "XPLACEHOLDER" in text.upper(): raise ValueError("Unrestored token")
                # Quotes outside an Android escaped token must be escaped for AAPT.
                text = re.sub(r"(?<!\\)'", r"\\'", text)
                text = re.sub(r'(?<!\\)"', r'\\"', text)
                result[item["english"]] = text
            return result
        except urllib.error.HTTPError as error:
            if error.code in {403,429}: raise
            if attempt == 2: raise
            time.sleep(2)
        except (KeyError, ValueError):
            # A batch whose marker was translated differently can be retried as one string.
            if len(batch) > 1:
                result = {}
                for item in batch: result.update(translate([item]))
                return result
            raise

print(f"Translating {len(pending)} public UI strings in {len(batches)} batches", flush=True)
with ThreadPoolExecutor(max_workers=2) as pool:
    futures = [pool.submit(translate, batch) for batch in batches]
    for index, future in enumerate(as_completed(futures), 1):
        try: cache.update(future.result())
        except Exception as error:
            print(f"Batch failed: {error}", flush=True)
            continue
        CACHE.write_text(json.dumps(cache, ensure_ascii=False, indent=2), encoding="utf-8")
        print(f"Completed translation batch {index}/{len(batches)}", flush=True)

for item in items: item["node"].text = cache[item["english"]]
for path, root in documents:
    ET.indent(root, space="    ")
    content = '<?xml version="1.0" encoding="utf-8"?>\n' + ET.tostring(root, encoding="unicode") + '\n'
    path.write_text(content, encoding="utf-8")
    (RES / "values-vi" / path.name).write_text(content, encoding="utf-8")
print(f"Wrote Vietnamese defaults and complete values-vi resources ({len(documents)} files each)", flush=True)
