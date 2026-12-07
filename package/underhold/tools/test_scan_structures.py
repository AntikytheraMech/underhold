#!/usr/bin/env python3
"""Tests for scan-structures.py (no dependencies). Run: python3 tools/test_scan_structures.py"""
import importlib.util
import io
import json
import tempfile
import zipfile
from contextlib import redirect_stdout
from pathlib import Path

HERE = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location('scan', HERE / 'scan-structures.py')
scan = importlib.util.module_from_spec(spec)
spec.loader.exec_module(scan)

OUTPOST = {'spawn_overrides': {'monster': {'bounding_box': 'full_structure',
                                           'spawns': [{'type': 'minecraft:pillager', 'weight': 1}]}}}
SUPPRESS = {'spawn_overrides': {'monster': {'bounding_box': 'piece', 'spawns': []}}}
PLAIN = {'type': 'minecraft:jigsaw'}


def run(d):
    buf = io.StringIO()
    with redirect_stdout(buf):
        scan.main([str(d)])
    return buf.getvalue().splitlines()


def main():
    failures = []

    def check(cond, name):
        if not cond:
            failures.append(name)

    with tempfile.TemporaryDirectory() as tmp:
        d = Path(tmp)
        # folder pack
        f = d / 'folderpack/data/foo/worldgen/structure/sub'
        f.mkdir(parents=True)
        (f / 'outpost_a.json').write_text(json.dumps(OUTPOST))
        (d / 'folderpack/data/foo/worldgen/structure/plain.json').write_text(json.dumps(PLAIN))
        # zip pack with a top-level folder inside the zip
        with zipfile.ZipFile(d / 'zipped.zip', 'w') as z:
            z.writestr('Zipped Pack/data/bar/worldgen/structure/temple.json', json.dumps(SUPPRESS))
            z.writestr('Zipped Pack/data/bar/worldgen/structure/broken.json', '{not json')
            z.writestr('Zipped Pack/data/bar/worldgen/biome/x.json', '{}')
        # zip pack without top folder
        with zipfile.ZipFile(d / 'flat.zip', 'w') as z:
            z.writestr('data/baz/worldgen/structure/hut.json', json.dumps(OUTPOST))
        # unrelated file
        (d / 'readme.txt').write_text('x')

        lines = run(d)
        rows = {l.split('\t')[1]: l.split('\t')[2] for l in lines}
        check(rows.get('foo:sub/outpost_a') == 'monster[full_structure]: minecraft:pillager', 'folder pack, nested path')
        check(rows.get('foo:plain') == '-', 'structure without overrides')
        check(rows.get('bar:temple') == 'monster[piece]: (none: suppresses spawns)', 'zip with top folder, suppression')
        check(rows.get('bar:broken', '').startswith('PARSE ERROR'), 'parse error reported')
        check('bar:x' not in rows, 'biomes ignored')
        check(rows.get('baz:hut', '').startswith('monster[full_structure]'), 'flat zip')
        check(all(l.split('\t')[0] in ('folderpack', 'zipped.zip', 'flat.zip') for l in lines), 'pack column')

    print(f'scan-structures tests: {7 - len(failures)} passed, {len(failures)} failed')
    for f in failures:
        print('  FAIL', f)
    raise SystemExit(1 if failures else 0)


if __name__ == '__main__':
    main()
