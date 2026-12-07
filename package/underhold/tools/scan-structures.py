#!/usr/bin/env python3
"""List worldgen structures in data packs and their spawn_overrides.

Usage: scan-structures.py [datapacks dir ...]
Default dir: world/datapacks (relative to the current directory)
Output (tab-separated): pack  structure-id  spawn_overrides
Every structure with a non-empty "monster" override must be covered by
dangerous-structures or village-structures in the Underhold config.
"""
import json
import re
import sys
import zipfile
from pathlib import Path

RX = re.compile(r'^(?:[^/]+/)?data/([^/]+)/worldgen/structure/(.+)\.json$')


def entries(pack: Path):
    if pack.is_file() and pack.suffix == '.zip':
        with zipfile.ZipFile(pack) as z:
            for name in z.namelist():
                m = RX.match(name)
                if m:
                    yield m, z.read(name)
    elif pack.is_dir():
        for f in pack.rglob('*.json'):
            m = RX.match(f.relative_to(pack).as_posix())
            if m:
                yield m, f.read_bytes()


def describe(js: dict) -> str:
    parts = []
    for cat, o in (js.get('spawn_overrides') or {}).items():
        mobs = [s.get('type', '?') for s in o.get('spawns', [])]
        parts.append(f"{cat}[{o.get('bounding_box', '?')}]: {','.join(mobs) or '(none: suppresses spawns)'}")
    return '; '.join(parts) or '-'


def main(dirs):
    for d in dirs:
        for pack in sorted(Path(d).iterdir()):
            for m, raw in entries(pack):
                sid = f'{m.group(1)}:{m.group(2)}'
                try:
                    js = json.loads(raw)
                except ValueError as e:
                    print(f'{pack.name}\t{sid}\tPARSE ERROR {e}')
                    continue
                print(f'{pack.name}\t{sid}\t{describe(js)}')


if __name__ == '__main__':
    main(sys.argv[1:] or ['world/datapacks'])
