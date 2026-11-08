"""DISPOSABLE PoC-2 analysis (labels only). Usage: python an2.py lat|off|race <tsv names...> > out.txt
Restricts tick statistics to the scripted window (first mark .. last mark + 10 s) so idle time after an interrupted run is not counted."""
import sys, os, statistics as st
sys.path.insert(0, os.path.dirname(__file__))
from analyze import load_poll, load_marks, summ, pct, R_, kv


def window(marks):
    ts = [m['ts'] for m in marks]
    return min(ts), max(ts) + 10000


def row(label, v):
    if not v:
        return f"| {label} | 0 | - | - | - | - | - |"
    return f"| {label} | {len(v)} | {min(v):.0f} | {st.median(v):.0f} | {st.mean(v):.0f} | {pct(v,95):.0f} | {max(v):.0f} |"


def lat(name):
    p = R_(name)
    ev, ses, det, ticks, hdr = load_poll(p)
    h = kv(hdr[0][2:])
    marks = load_marks(p.replace('.tsv', '-marks.tsv'))
    obs = [m for m in marks if m['what'] == 'OBS']
    lo, hi = window(marks)
    tk = [t for t in ticks if lo <= t['t'] <= hi]
    evw = [e for e in ev if lo <= e['seen'] <= hi]
    d_ok, per = [], []
    for m in obs:
        d = [x for x in det if m['ts'] - 100 <= x['start'] <= m['ts'] + 3000]
        if d:
            per.append((m['rep'], d[0]['latencyMs'], d[0]['start'] - m['ts']))
            d_ok.append(d[0]['latencyMs'])
        else:
            per.append((m['rep'], None, None))
    lag = [e['lag'] for e in evw]
    q = [t['q'] for t in tk]
    late = [t['late'] for t in tk]
    nd = [x['notifyReturnedAt'] - x['detectedAt'] for x in det if x['notifyReturnedAt'] > 0]
    print(f"## {name}: interval={h['intervalMs']} ms, Threshold={h['threshMs']} ms, reps={len(obs)}, detections={len(d_ok)}")
    print('per-rep latency ms:', [p_[1] for p_ in per])
    print('| metric (ms) | n | min | median | mean | p95 | max |')
    print('|---|---|---|---|---|---|---|')
    print(row('detection latency (detectedAt - (start event + Threshold))', d_ok))
    print(row('event delivery lag (seenAt - event timestamp)', lag))
    print(row('notify() return - detect', nd))
    print(row('queryEvents+iterate cost', [int(round(x)) for x in q]))
    print(row('poll tick lateness', late))
    print(f"ticks={len(tk)} window_s={(hi-lo)/1000:.0f}")
    print()


def off(name):
    """Screen-off runs: ticks while the screen is off, lateness and gaps between consecutive ticks."""
    p = R_(name)
    ev, ses, det, ticks, hdr = load_poll(p)
    h = kv(hdr[0][2:])
    marks = load_marks(p.replace('.tsv', '-marks.tsv'))
    offs = [m['ts'] for m in marks if m['what'] == 'SCREEN_OFF']
    ons = [m['ts'] for m in marks if m['what'] == 'SCREEN_ON']
    print(f"## {name}: interval={h['intervalMs']} ms, reps={len(offs)}")
    gaps_all, late_all, n_all = [], [], 0
    for o, n in zip(offs, ons):
        tk = [t for t in ticks if o + 2000 <= t['t'] <= n]
        g = [b['t'] - a['t'] for a, b in zip(tk, tk[1:])]
        exp = (n - o - 2000) / int(h['intervalMs'])
        print(f"  rep: off_s={(n-o)/1000:.1f} ticks_during_off={len(tk)} expected~{exp:.0f} max_gap_ms={max(g) if g else None} med_gap_ms={st.median(g) if g else None}")
        gaps_all += g; late_all += [t['late'] for t in tk]; n_all += len(tk)
    print(row('tick gap while screen off (ms)', gaps_all))
    print(row('tick lateness while screen off (ms)', late_all))
    # events seen right after screen on that belong to the off period
    for o, n in zip(offs, ons):
        e = [x for x in ev if o - 100 <= x['ts'] <= n + 3000]
        print('  events:', [(x['ts'] - o, x['type'], x['lab'], x['lag']) for x in e])
    print()


def race(name):
    p = R_(name)
    ev, ses, det, ticks, hdr = load_poll(p)
    h = kv(hdr[0][2:])
    marks = load_marks(p.replace('.tsv', '-marks.tsv'))
    offs = [m for m in marks if m['what'] == 'SCREEN_OFF']
    print(f"## {name}: interval={h['intervalMs']} ms, reps={len(offs)} (screen off ~1 s before Threshold)")
    nd = 0
    for m in offs:
        sc = [e for e in ev if e['type'] == 'SCREEN_NON_INTERACTIVE' and m['ts'] - 100 <= e['ts'] <= m['ts'] + 3000]
        starts = [s for s in ses if s['kind'] == 'START' and m['ts'] - 20000 <= int(s['ts']) <= m['ts']]
        d = [x for x in det if starts and x['start'] == int(starts[-1]['ts'])]
        ends = [s for s in ses if s['kind'] == 'END' and m['ts'] - 100 <= int(s['ts']) <= m['ts'] + 3000]
        rel = lambda t: t - starts[-1]['ts'] if starts else None
        if d:
            nd += 1
        print(f"  rep: screen-off event at +{sc[0]['ts']-int(starts[-1]['ts']) if sc and starts else None} ms after Session start (Threshold {h['threshMs']}), screen-off event seenAt lag {sc[0]['lag'] if sc else None} ms, "
              f"DETECTED={'yes, at +%d ms after start' % (d[0]['detectedAt']-d[0]['start']) if d else 'no'}")
    print(f"  detections despite screen off: {nd}/{len(offs)}")
    print()


if __name__ == '__main__':
    c = sys.argv[1]
    for n in sys.argv[2:]:
        {'lat': lat, 'off': off, 'race': race}[c](n)
