"""Считает по моделям 1-го лица длинную ось, нормаль плоскости и центр каждого скина."""
import json, glob, os, sys
import numpy as np
# аргумент: assets/toolskins с ПОЛНЫМ набором моделей (например, из собранного jar)
A = sys.argv[1] if len(sys.argv) > 1 else 'src/main/resources/assets/toolskins'
HANDHELD = {'rotation': [0, -90, 25], 'translation': [1.13, 3.2, 1.13], 'scale': [0.68, 0.68, 0.68]}

def load(n): return json.load(open(f'{A}/models/item/{n}.json'))

def pick(node):
    if node['type'] == 'minecraft:model': return node['model']
    if 'fallback' in node: return pick(node['fallback'])
    raise ValueError(node['type'])

def rot(axis, deg):
    c, s = np.cos(np.radians(deg)), np.sin(np.radians(deg))
    m = {0: [[1,0,0],[0,c,-s],[0,s,c]], 1: [[c,0,s],[0,1,0],[-s,0,c]], 2: [[c,-s,0],[s,c,0],[0,0,1]]}
    return np.array(m[axis])

def analyse(sid):
    m = load(pick(json.load(open(f'{A}/items/{sid}.json'))['model']).split('item/')[1])
    disp, els, parent = dict(m.get('display', {})), m.get('elements'), m.get('parent', '')
    while parent.startswith('toolskins:item/'):
        q = load(parent.split('item/')[1])
        for k, v in q.get('display', {}).items(): disp.setdefault(k, v)
        els, parent = els or q.get('elements'), q.get('parent', '')
    d = disp.get('firstperson_righthand', HANDHELD if parent.endswith('handheld') else {})
    r = d.get('rotation', [0, 0, 0]); t = np.array(d.get('translation', [0, 0, 0])) / 16
    s = np.array(d.get('scale', [1, 1, 1]))
    R = rot(0, r[0]) @ rot(1, r[1]) @ rot(2, r[2])
    if not els:
        lo_axis, normal, centre = R @ np.array([1,1,0]) / 2**0.5, R @ np.array([0,0,1.]), t
    else:
        pts, ws = [], []
        for e in els:
            a, b = np.array(e['from'], float), np.array(e['to'], float)
            g = [a + (b - a) * np.array([i, j, k]) / 6 for i in (1,3,5) for j in (1,3,5) for k in (1,3,5)]
            er = e.get('rotation')
            if er and 'angle' in er:
                o = np.array(er['origin'], float)
                M = rot('xyz'.index(er['axis']), er['angle'])
                g = [o + M @ (p - o) for p in g]
            pts += g
            ws += [max(np.prod(np.maximum(b - a, 0.25)), 1e-3) / 27] * 27
        P = (np.array(pts) - 8) / 16; w = np.array(ws)
        mean = (P * w[:, None]).sum(0) / w.sum()
        C = ((P - mean) * w[:, None]).T @ (P - mean) / w.sum()
        vals, vecs = np.linalg.eigh(C)
        lo_axis, normal = R @ (s * vecs[:, 2]), R @ (vecs[:, 0] / s)
        centre = t + R @ (s * mean)
    lo_axis = lo_axis / np.linalg.norm(lo_axis); normal = normal / np.linalg.norm(normal)
    if lo_axis[1] < 0: lo_axis = -lo_axis
    if normal[0] < 0: normal = -normal
    return np.concatenate([lo_axis, normal, np.clip(centre, -0.6, 0.6)])

rows, failed = [], []
for f in sorted(glob.glob(f'{A}/items/*.json')):
    sid = os.path.basename(f)[:-5]
    if sid.startswith('custom'): continue
    try: rows.append((sid, analyse(sid)))
    except Exception as ex: failed.append((sid, repr(ex)))

body = ''.join(f'\t\tput("{sid}", ' + ', '.join(f'{x:.3f}f' for x in v) + ');\n' for sid, v in rows)
default = analyse('x_sekai_sword_frost_1')
java = '''package com.toolskins.client.anim;

import java.util.HashMap;
import java.util.Map;

/**
 * СГЕНЕРИРОВАНО tools/gen_axes.py из моделей 1-го лица, правая рука.
 * {длинная ось xyz, нормаль плоскости клинка xyz, центр модели xyz}.
 */
public final class ModelAxes {
\tprivate static final Map<String, float[]> AXES = new HashMap<>();
\t/** Обычный handheld-спрайт: ванильные предметы, свои рисунки, новый импорт. */
\tprivate static final float[] HANDHELD = {''' + ', '.join(f'{x:.3f}f' for x in default) + '''};

\tstatic {
''' + body + '''\t}

\tprivate ModelAxes() {
\t}

\tprivate static void put(String id, float... axes) {
\t\tAXES.put(id, axes);
\t}

\t/** Без аллокаций: можно вызывать каждый кадр. Массив не изменять. */
\tpublic static float[] of(String id) {
\t\treturn AXES.getOrDefault(id, HANDHELD);
\t}
}
'''
open('src/client/java/com/toolskins/client/anim/ModelAxes.java', 'w').write(java)
print(len(rows), 'failed', len(failed), failed[:5])
