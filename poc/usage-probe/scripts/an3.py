"""DISPOSABLE. S10 summary (observed app force-stopped while in the foreground). Labels only."""
import sys, os, collections
sys.path.insert(0, os.path.dirname(__file__))
from analyze import load_poll, load_marks, R_

ev, ses, det, ticks, hdr = load_poll(R_('poc1-S10.tsv'))
marks = [m for m in load_marks(R_('poc1-C-marks.tsv')) if m['sc'] == 'S10_obs_killed']
print('events', len(ev), collections.Counter(e['type'] + '/' + e['lab'] for e in ev))
for r in range(1, 6):
    ms = {m['what']: m['ts'] for m in marks if m['rep'] == str(r)}
    t0 = ms['OBS_FORCE_STOP']
    e = [(x['ts'] - t0, x['type'], x['lab']) for x in ev if t0 - 100 <= x['ts'] <= ms['SCREEN_ON'] + 3000]
    s = [(int(x['ts']) - t0, x['kind'], x['reason']) for x in ses if t0 - 25000 <= int(x['ts']) <= ms['SCREEN_ON'] + 3000]
    d = [x['detectedAt'] - t0 for x in det if t0 - 25000 <= x['start'] <= t0]
    print('rep', r, 'events', e)
    print('   sessions', s, 'detect(ms after force-stop)', d)
