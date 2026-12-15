"""Stream diagnostic logs; quantify completed flows, self-targets and rapid reverse-flow patterns (not data lineage)."""
import argparse,csv,json
from collections import Counter,defaultdict
from pathlib import Path
p=argparse.ArgumentParser(description=__doc__); p.add_argument('--input',type=Path,required=True); p.add_argument('--out',type=Path,required=True); p.add_argument('--window-ms',type=int,default=60000); a=p.parse_args(); a.out.mkdir(parents=True,exist_ok=True)
if a.window_ms<0: p.error('Nonnegative window required')
summary=[]; flows=[]
with (a.input/'manifest.csv').open(newline='',encoding='utf-8') as f: manifest=list(csv.DictReader(f))
with (a.input/'results.csv').open(newline='',encoding='utf-8') as f: results={(r['strategy'],r['devices'],r['seed'],float(r['activation_ratio']),float(r['transfer_divider']),float(r['min_improvement'])):r for r in csv.DictReader(f)}
for run in manifest:
    pending={}; totals=Counter(); counts=Counter(); last={}; violations=0; reverse=0; self_bytes=0; self_starts=0; failed=0; starts=0; completed=0
    with (a.input/run['log']).open(encoding='utf-8',errors='replace') as f:
        for line in f:
            if not line.startswith('OFFLOAD_EVENT,'): continue
            _,tid,t,event,strategy,src,dst,sa,da,b,sl,dl,sb,db,self_flag=next(csv.reader([line])); tid=int(tid); t=int(t); b=int(b); key=(src,dst); identity=(src,dst,sa,da,b)
            if event=='START':
                starts+=1; self_starts+=self_flag=='true'; violations+=tid in pending; pending[tid]=identity
            elif event in ('COMPLETED','FAILED'):
                violations+=pending.pop(tid,None)!=identity
                if event=='FAILED': failed+=1; continue
                completed+=1; totals[key]+=b; counts[key]+=1; self_bytes+=b if self_flag=='true' else 0
                if src!=dst and (dst,src) in last and 0<=t-last[(dst,src)]<=a.window_ms: reverse+=1
                last[key]=t
            else: violations+=1
    k=(run['strategy'],run['devices'],run['seed'],float(run['activation_ratio']),float(run['transfer_divider']),float(run['min_improvement'])); result=results.get(k); expected=int(result['offloaded_bytes']) if result else None
    summary.append(dict(run_id=run['run_id'],strategy=run['strategy'],devices=run['devices'],seed=run['seed'],status=run['status'],starts=starts,completed=completed,failed=failed,unresolved=len(pending),trace_violations=violations,self_starts=self_starts,self_completed_bytes=self_bytes,completed_bytes=sum(totals.values()),expected_bytes=expected,byte_difference=None if expected is None else sum(totals.values())-expected,reverse_flow_events=reverse,window_ms=a.window_ms))
    for (src,dst),b in totals.items(): flows.append(dict(run_id=run['run_id'],source=src,destination=dst,bytes=b,transfers=counts[(src,dst)]))
for name,rows,fields in [('event_summary',summary,list(summary[0]) if summary else ['run_id']),('directional_flows',flows,['run_id','source','destination','bytes','transfers'])]:
    with (a.out/(name+'.csv')).open('w',newline='',encoding='utf-8') as f: w=csv.DictWriter(f,fieldnames=fields); w.writeheader(); w.writerows(rows)
print('Reverse-flow events are temporal proxies, not evidence of identical data returning. Check trace byte differences and run status.')
