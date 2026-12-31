"""Procura faces sobrepostas (mesmo plano, mesma direção, área em comum) nos modelos montados: elas piscam no jogo.

Uso:  python art/tools/check_overlap.py [nome ...]   (sem nome: todos em models/block/formed)
"""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
FORMED = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'golemmancy', 'models', 'block', 'formed')
AXIS = {'west': (0, 0), 'east': (0, 1), 'down': (1, 0), 'up': (1, 1), 'north': (2, 0), 'south': (2, 1)}


def faces(model):
    for i, e in enumerate(model.get('elements', [])):
        if e.get('rotation'):
            continue
        f, t = e['from'], e['to']
        for name in e.get('faces', {}):
            k, hi = AXIS[name]
            plane = t[k] if hi else f[k]
            others = [j for j in range(3) if j != k]
            rect = (f[others[0]], t[others[0]], f[others[1]], t[others[1]])
            yield name, plane, rect, i


def check(path):
    model = json.load(open(path, encoding='utf-8'))
    by_plane = {}
    for name, plane, rect, i in faces(model):
        by_plane.setdefault((name, plane), []).append((rect, i))
    bad = []
    for (name, plane), rects in by_plane.items():
        for a in range(len(rects)):
            for b in range(a + 1, len(rects)):
                (r1, i), (r2, j) = rects[a], rects[b]
                w = min(r1[1], r2[1]) - max(r1[0], r2[0])
                h = min(r1[3], r2[3]) - max(r1[2], r2[2])
                if w > 1e-6 and h > 1e-6:
                    bad.append((name, plane, i, j))
    return bad


def main():
    names = sys.argv[1:] or sorted(os.path.relpath(os.path.join(d, f), FORMED)[:-5].replace(os.sep, '/')
                                   for d, _, fs in os.walk(FORMED) for f in fs if f.endswith('.json'))
    total = 0
    for n in names:
        bad = check(os.path.join(FORMED, n + '.json'))
        total += len(bad)
        print(n.ljust(18), 'ok' if not bad else '%d faces sobrepostas, ex.: %s' % (len(bad), bad[:3]))
    sys.exit(1 if total else 0)


if __name__ == '__main__':
    main()
