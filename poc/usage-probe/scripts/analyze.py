"""DISPOSABLE PoC analysis. Reads labelled raw captures from scratch/raw (git-ignored) and prints aggregated tables.
Usage: python analyze.py census|events|gt|tol|restart|ret|lat <args>
Only labels (OBS, SEC, SELF, SYS, OTHER, NONE) appear in the data; no package names are read or printed."""
import sys, glob, os, statistics as st, collections, json

RAW = os.path.join(os.path.dirname(__file__), '..', '..', '..', 'scratch', 'raw')


def kv(parts):
    d = {}
    for p in parts:
        if '=' in p:
            k, v = p.split('=', 1)
            d[k] = v
    return d


def load_poll(path):
    ev, ses, det, ticks, hdr = [], [], [], [], []
    for line in open(path, encoding='utf-8', errors='replace'):
        f = line.rstrip('\n').split('\t')
        if not f or not f[0]:
            continue
        k = f[0]
        if k == 'E':
            d = kv(f[4:])
            ev.append(dict(ts=int(f[1]), type=f[2], lab=f[3], seen=int(d['seenAt']), lag=int(d['lagMs']), dup=int(d.get('dupBoundary', 0))))
        elif k == 'S':
            d = kv(f[3:])
            ses.append(dict(kind=f[1], ts=int(f[2]), reason=(f[3] if f[1] == 'END' else ''), **{a: b for a, b in d.items()}))
        elif k == 'D':
            d = kv(f[2:])
            det.append({a: int(b) for a, b in d.items()})
        elif k == 'T':
            d = kv(f[2:])
            ticks.append(dict(t=int(f[1]), q=float(d['queryMs']), new=int(d['new']), raw=int(d.get('raw', d['new'])), late=int(d['lateMs'])))
        elif k == 'H':
            hdr.append(f)
    return ev, ses, det, ticks, hdr


def load_marks(path):
    m = []
    for line in open(path, encoding='utf-8', errors='replace'):
        f = line.rstrip('\n').split('\t')
        if len(f) >= 5 and f[0] == 'M' and f[1].isdigit():
            m.append(dict(ts=int(f[1]), sc=f[2], rep=f[3], what=f[4]))
    return m


def pct(v, p):
    if not v:
        return None
    v = sorted(v)
    k = (len(v) - 1) * p / 100.0
    lo, hi = int(k), min(int(k) + 1, len(v) - 1)
    return v[lo] + (v[hi] - v[lo]) * (k - lo)


def summ(v, unit=''):
    if not v:
        return 'n=0'
    s = f"n={len(v)} min={min(v):.0f} med={st.median(v):.0f} mean={st.mean(v):.0f} p95={pct(v,95):.0f} max={max(v):.0f}"
    return s + unit


def sessions_from_events(ev, tol, obs='OBS'):
    """Offline SessionTracker: same rules as the probe (continuous use of OBS, tolerance, screen off ends)."""
    out, cur = [], None
    for e in sorted(ev, key=lambda x: (x['ts'])):
        t, lab, ty = e['ts'], e['lab'], e['type']
        if lab == obs and ty == 'ACTIVITY_RESUMED':
            if cur is None:
                cur = dict(start=t, leave=None)
            elif cur['leave'] is not None:
                if t - cur['leave'] <= tol:
                    cur['leave'] = None
                else:
                    out.append((cur['start'], cur['leave'], 'TOL')); cur = dict(start=t, leave=None)
        elif lab == obs and ty == 'ACTIVITY_PAUSED':
            if cur is not None and cur['leave'] is None:
                cur['leave'] = t
        elif ty == 'SCREEN_NON_INTERACTIVE':
            if cur is not None:
                out.append((cur['start'], cur['leave'] if cur['leave'] is not None else t, 'SCREEN_OFF')); cur = None
        # leave expiry without a later event is closed at the end
    if cur is not None:
        out.append((cur['start'], cur['leave'] if cur['leave'] is not None else None, 'OPEN'))
    return out


# ---------------- ground truth from scripted marks ----------------
ENTER = {'OBS', 'OBS_LAUNCH', 'OBS_BACK', 'RETURN', 'AFTER_OBS', 'OUTAGE_OBS'}
LEAVE = {'HOME', 'LEAVE_HOME', 'BREAK_HOME', 'PROBE_APP', 'SECOND_APP', 'OUTAGE_HOME', 'OUTAGE_SECOND', 'AFTER_HOME', 'OBS_FORCE_STOP'}
OFF = {'SCREEN_OFF', 'BREAK_OFF'}


def gt_sessions(marks, tol=30000):
    """Sessions from the script only. Shade/quick settings do not leave the app (it stays visible). Recents and dialer UI do."""
    out, cur = [], None
    fg_obs = False   # the observed app is the visible foreground app (survives screen off; no lock screen on this device)
    for m in marks:
        w, sc = m['what'], m['sc']
        leave = w in LEAVE or (w == 'INTERRUPT' and sc.split('_')[0] in ('S6c', 'S6d'))
        if w in ('SCREEN_ON', 'BREAK_ON') and fg_obs:
            w = 'OBS'   # waking the screen shows the app that was in the foreground again
        if w in ENTER:
            fg_obs = True
        elif leave:
            fg_obs = False
        if w in ENTER:
            if cur is None:
                cur = dict(start=m['ts'], leave=None, sc=sc, rep=m['rep'])
            elif cur['leave'] is not None:
                if m['ts'] - cur['leave'] <= tol:
                    cur['leave'] = None
                else:
                    out.append(cur); cur = dict(start=m['ts'], leave=None, sc=sc, rep=m['rep'])
        elif leave:
            if cur is not None and cur['leave'] is None:
                cur['leave'] = m['ts']
        elif w in OFF:
            if cur is not None:
                cur['end'] = cur['leave'] if cur['leave'] is not None else m['ts']
                out.append(cur); cur = None
    if cur is not None:
        out.append(cur)
    for s in out:
        s.setdefault('end', s.get('leave'))
    return out


def cmd_census(files):
    c = collections.Counter()
    for p in files:
        ev = load_poll(p)[0]
        for e in ev:
            c[(e['type'], e['lab'])] += 1
    for (t, l), n in sorted(c.items()):
        print(f"{t}\t{l}\t{n}")


def cmd_events(poll, marks_path, window=3000):
    """For each (scenario, action) mark: which events follow within `window` ms, offset from the command time."""
    ev = load_poll(poll)[0]
    marks = load_marks(marks_path)
    agg = collections.defaultdict(lambda: collections.defaultdict(list))
    cnt = collections.Counter()
    for i, m in enumerate(marks):
        if m['what'] in ('SWIPE',) or m['what'] == '':
            continue
        nxt = marks[i + 1]['ts'] if i + 1 < len(marks) else m['ts'] + window
        hi = min(m['ts'] + window, nxt)
        key = (m['sc'].split('_')[0] if m['sc'].startswith('S6') or m['sc'].startswith('S7') else m['sc'], m['what'])
        cnt[key] += 1
        seen = set()
        for e in ev:
            if m['ts'] - 50 <= e['ts'] < hi:
                tk = (e['type'], e['lab'])
                agg[key][tk].append(e['ts'] - m['ts'])
    for key in sorted(agg):
        print(f"== {key[0]} / {key[1]}  (marks n={cnt[key]})")
        for tk, offs in sorted(agg[key].items(), key=lambda kv_: st.median(kv_[1])):
            print(f"   {tk[0]:26s} {tk[1]:6s} occurrences={len(offs):3d}  per-mark={len(offs)/cnt[key]:.2f}  offset_ms med={st.median(offs):.0f} min={min(offs)} max={max(offs)}")


def cmd_gt(poll, marks_path, tol=30000):
    ev, ses, det, ticks, hdr = load_poll(poll)
    marks = load_marks(marks_path)
    gt = gt_sessions(marks, tol)
    # online tracker sessions
    on, cur = [], None
    for s in ses:
        if s['kind'] == 'START':
            cur = int(s['ts'])
        elif s['kind'] == 'END' and cur is not None:
            on.append((cur, int(s['ts']), s['reason'], int(s['decidedAt'].replace('decidedAt=', '')) if 'decidedAt' in s else 0)); cur = None
    off = sessions_from_events(ev, tol)
    print(f"ground-truth sessions={len(gt)} online tracker sessions={len(on)} offline reconstruction={len(off)}")
    rows, miss = [], 0
    used = set()
    for g in gt:
        best = None
        for j, o in enumerate(on):
            if j in used:
                continue
            if abs(o[0] - g['start']) < 4000:
                best = j; break
        if best is None:
            miss += 1
            print(f"  GT {g['sc']} rep={g['rep']}: NO tracker session (gt dur {(g['end']-g['start'])/1000:.1f}s)")
            continue
        used.add(best)
        o = on[best]
        gd = g['end'] - g['start']; od = o[1] - o[0]
        rows.append(dict(sc=g['sc'], rep=g['rep'], gd=gd, od=od, ds=o[0] - g['start'], de=o[1] - g['end'], reason=o[2], decide_delay=o[3] - o[1]))
    spurious = [o for j, o in enumerate(on) if j not in used]
    print(f"matched={len(rows)} missed={miss} spurious tracker sessions={len(spurious)}")
    by = collections.defaultdict(list)
    for r in rows:
        by[r['sc'].split('_')[0] if r['sc'].startswith('S6') else r['sc']].append(r)
    for sc, rs in by.items():
        print(f"{sc:8s} n={len(rs):2d} gt_dur_s med={st.median([r['gd'] for r in rs])/1000:.1f} | dur error ms: {summ([r['od']-r['gd'] for r in rs])} | start err ms: {summ([r['ds'] for r in rs])} | end err ms: {summ([r['de'] for r in rs])} | reasons={dict(collections.Counter(r['reason'] for r in rs))}")
    allerr = [abs(r['od'] - r['gd']) for r in rows]
    print('ALL abs duration error ms:', summ(allerr))
    print('end decision delay ms (decidedAt - end event ts):', summ([r['decide_delay'] for r in rows]))
    for o in spurious:
        nm = [m for m in marks if m['ts'] <= o[0] + 100][-1:]
        print('  spurious tracker session', o[1] - o[0], o[2], ('after mark %s/%s/%s +%.1fs' % (nm[0]['sc'], nm[0]['rep'], nm[0]['what'], (o[0] - nm[0]['ts']) / 1000)) if nm else '')
    for g in gt:
        pass
    # OBS pauses that no scripted action explains (external interruption)
    lv = [m['ts'] for m in marks if m['what'] in LEAVE or m['what'] in OFF or m['what'] == 'INTERRUPT']
    for e in ev:
        if e['lab'] == 'OBS' and e['type'] == 'ACTIVITY_PAUSED' and not any(-600 <= e['ts'] - t <= 3500 for t in lv):
            near = [m for m in marks if m['ts'] <= e['ts']][-1:]
            print(f"  UNEXPLAINED OBS pause at {e['ts']} after mark {near[0]['sc']}/{near[0]['rep']}/{near[0]['what']} (+{(e['ts']-near[0]['ts'])/1000:.1f}s)" if near else '  UNEXPLAINED OBS pause')


def cmd_tol(poll, marks_path):
    """S7: per rep, event gap (OBS PAUSED -> next OBS RESUMED) and whether the online tracker kept the Session (no new START at the return)."""
    ev, ses, det, ticks, hdr = load_poll(poll)
    marks = load_marks(marks_path)
    starts = {int(s['ts']) for s in ses if s['kind'] == 'START'}
    res = collections.defaultdict(list)
    for sc in sorted({m['sc'] for m in marks if m['sc'].startswith('S7')}):
        for rep in sorted({m['rep'] for m in marks if m['sc'] == sc}):
            ms = {m['what']: m['ts'] for m in marks if m['sc'] == sc and m['rep'] == rep}
            pa = [x['ts'] for x in ev if x['lab'] == 'OBS' and x['type'] == 'ACTIVITY_PAUSED' and ms['LEAVE_HOME'] - 100 <= x['ts'] <= ms['LEAVE_HOME'] + 2000]
            rs = [x['ts'] for x in ev if x['lab'] == 'OBS' and x['type'] == 'ACTIVITY_RESUMED' and ms['RETURN'] - 100 <= x['ts'] <= ms['RETURN'] + 2000]
            if not pa or not rs:
                res[sc].append((ms['RETURN'] - ms['LEAVE_HOME'], None, 'no-events')); continue
            res[sc].append((ms['RETURN'] - ms['LEAVE_HOME'], rs[0] - pa[0], 'SPLIT' if rs[0] in starts else 'CONTINUED'))
    for sc, rows in res.items():
        print(f"{sc}: reps={len(rows)} script_gap_ms={[r[0] for r in rows]} event_gap_ms={[r[1] for r in rows]} outcome={[r[2] for r in rows]}")


def cmd_restart(prefix):
    """S8/S9: per rep compare run a + run b with a full dump of the last 90 s."""
    for rep in range(1, 6):
        fa, fb, fd = [os.path.join(RAW, f"{prefix}-{rep}-{x}.tsv") for x in ('a', 'b', 'dump')]
        if not all(os.path.exists(f) for f in (fa, fb, fd)):
            print(f'rep {rep}: files missing'); continue
        ea = load_poll(fa)[0]; eb = load_poll(fb)[0]
        hb = load_poll(fb)[4]
        dump = []
        hdrline = None
        for line in open(fd, encoding='utf-8', errors='replace'):
            f = line.rstrip('\n').split('\t')
            if f[0] == 'E':
                dump.append((int(f[1]), f[2], f[3]))
            elif f[0] == 'H':
                hdrline = f
        dfrom = int(kv(hdrline[2:])['from'])
        keysa = collections.Counter((e['ts'], e['type'], e['lab']) for e in ea)
        keysb = collections.Counter((e['ts'], e['type'], e['lab']) for e in eb)
        dups_b = sum(1 for e in eb if e['dup'])
        union = collections.Counter(); union.update(keysa); union.update(keysb)
        dumpk = collections.Counter(dump)
        # only compare events that the probe could have seen: from first poll start
        first = load_poll(fa)[4][0]
        start_a = int(kv(first[2:])['wall'])
        stop_b = int(kv(hb[-1][2:])['wall'])
        d_in = collections.Counter({k: v for k, v in dumpk.items() if start_a <= k[0] <= stop_b})
        missing = d_in - union
        extra = union - d_in
        overlap = sum((keysa & keysb).values())
        resume_hdr = kv(hb[0][2:])
        print(f"rep {rep}: dump_events(from run-a start)={sum(d_in.values())} a={sum(keysa.values())} b={sum(keysb.values())} b_boundary_dup_flagged={dups_b} a_and_b_identical={overlap} missing_from_union={sum(missing.values())} extra_in_union={sum(extra.values())} resume_gap_ms={resume_hdr.get('gapMs')} {[ (k[1],k[2]) for k in missing] if missing else ''}")


def cmd_ret(path):
    for line in open(path, encoding='utf-8'):
        f = line.rstrip('\n').split('\t')
        if f[0] == 'R':
            d = kv(f[2:])
            print(f"{f[1]:22s} events={d['events']:>6s} oldestAgeHours={d['oldestAgeHours']:>8s} queryMs={d['queryMs']:>7s}")
        elif f[0] == 'H':
            print(' '.join(f))


def cmd_lat(*files):
    allv = []
    for p in files:
        ev, ses, det, ticks, hdr = load_poll(p)
        h = kv(hdr[0][2:])
        marksp = p.replace('.tsv', '-marks.tsv')
        marks = [m for m in load_marks(marksp) if m['what'] in ('OBS',)] if os.path.exists(marksp) else []
        lat, lat_cmd, nd, lag = [], [], [], []
        for d in det:
            lat.append(d['latencyMs'])
            pre = [m for m in marks if m['ts'] <= d['start'] + 50]
            if pre and d['start'] - pre[-1]['ts'] < 3000:
                lat_cmd.append(d['detectedAt'] - (pre[-1]['ts'] + int(h['threshMs'])))
            if d['notifyReturnedAt'] > 0:
                nd.append(d['notifyReturnedAt'] - d['detectedAt'])
        reps = len([m for m in marks])
        lagv = [e['lag'] for e in ev]
        qv = [t['q'] for t in ticks]
        late = [t['late'] for t in ticks]
        print(f"{os.path.basename(p)} interval={h['intervalMs']} thresh={h['threshMs']} reps(marks)={reps} detections={len(det)}")
        print(f"   latency vs event-start+Thr (ms): {summ(lat)}")
        print(f"   latency vs command+Thr (ms):     {summ(lat_cmd)}")
        print(f"   notify() return - detect (ms):   {summ(nd)}")
        print(f"   event delivery lag (ms):         {summ(lagv)}")
        print(f"   queryEvents cost ms:             min={min(qv):.1f} med={st.median(qv):.1f} p95={pct(qv,95):.1f} max={max(qv):.1f} ticks={len(ticks)}")
        print(f"   tick lateness (ms):              {summ(late)}")
        allv += lat
    return allv


def rows_for(poll, marks_path, tol=30000):
    ev, ses, det, ticks, hdr = load_poll(poll)
    marks = load_marks(marks_path)
    gt = gt_sessions(marks, tol)
    on, cur = [], None
    for s in ses:
        if s['kind'] == 'START':
            cur = int(s['ts'])
        elif s['kind'] == 'END' and cur is not None:
            on.append((cur, int(s['ts']), s['reason'], int(s['decidedAt'].replace('decidedAt=', '')) if 'decidedAt' in s else 0)); cur = None
    unexpl = []
    lv = [m['ts'] for m in marks if m['what'] in LEAVE or m['what'] in OFF or m['what'] == 'INTERRUPT']
    for e in ev:
        if e['lab'] == 'OBS' and e['type'] == 'ACTIVITY_PAUSED' and not any(-600 <= e['ts'] - t <= 3500 for t in lv):
            unexpl.append(e['ts'])
    rows, used = [], set()
    for g in gt:
        best = next((j for j, o in enumerate(on) if j not in used and abs(o[0] - g['start']) < 4000), None)
        if best is None:
            continue
        used.add(best)
        o = on[best]
        bad = any(g['start'] - 1000 <= u <= (g['end'] or g['start']) + 3500 for u in unexpl)
        rows.append(dict(sc=g['sc'].split('_')[0] if g['sc'].startswith('S6') else g['sc'], rep=g['rep'], gd=g['end'] - g['start'], od=o[1] - o[0],
                         ds=o[0] - g['start'], de=o[1] - g['end'], reason=o[2], dd=o[3] - o[1], bad=bad))
    return rows, len(gt), len(on)


def cmd_gtall(specs):
    allrows = []
    for sp in specs:
        poll, marks_path = sp.split(',')[:2]
        excl = {tuple(x.split('/')) for x in sp.split(',')[2:]}
        rows, ng, no = rows_for(R_(poll), R_(marks_path))
        kept = [r for r in rows if not r['bad'] and (r['sc'], str(r['rep'])) not in excl]
        print(f"{poll}: GT sessions={ng} tracker sessions={no} matched={len(rows)} used={len(kept)} excluded={len(rows)-len(kept)}")
        allrows += kept
    err = [abs(r['od'] - r['gd']) for r in allrows]
    print('ALL n=%d |duration error| ms: %s' % (len(allrows), summ(err)))
    print('signed start error ms (tracker START - command):', summ([r['ds'] for r in allrows]))
    print('signed end error ms (tracker END - command):', summ([r['de'] for r in allrows]))
    print('reasons:', dict(collections.Counter(r['reason'] for r in allrows)))
    scr = [r['dd'] for r in allrows if r['reason'] == 'SCREEN_OFF']
    tol_ = [r['dd'] for r in allrows if r['reason'] == 'TOLERANCE_EXPIRED']
    print('decision delay after end event, SCREEN_OFF (ms):', summ(scr))
    print('decision delay after leave ts, TOLERANCE_EXPIRED (ms; includes the 30 s wait):', summ(tol_))
    by = collections.defaultdict(list)
    for r in allrows:
        by[r['sc']].append(r)
    for k, v in sorted(by.items()):
        print(f"  {k:10s} n={len(v):2d} gt_dur_s med={st.median([r['gd'] for r in v])/1000:.1f} |dur err| ms {summ([abs(r['od']-r['gd']) for r in v])}")


def R_(n):
    return os.path.join(RAW, n)


if __name__ == '__main__':
    c = sys.argv[1]
    a = sys.argv[2:]
    R = lambda n: os.path.join(RAW, n)
    if c == 'census': cmd_census([R(x) for x in a])
    elif c == 'events': cmd_events(R(a[0]), R(a[1]))
    elif c == 'gt': cmd_gt(R(a[0]), R(a[1]))
    elif c == 'tol': cmd_tol(R(a[0]), R(a[1]))
    elif c == 'restart': cmd_restart(a[0])
    elif c == 'ret': cmd_ret(R(a[0]))
    elif c == 'gtall': cmd_gtall(a)
    elif c == 'lat': cmd_lat(*[R(x) for x in a])


