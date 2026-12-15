"""Reproduce final benchmark summaries and paired completion-time comparisons."""
import argparse
from pathlib import Path
import zipfile
import pandas as pd
import numpy as np
from scipy import stats

METRICS = ['completion_minutes','energy_kwh','cost','offloaded_bytes','traffic_amplification','network_time_ms','vm_count','task_count']

def read(path):
    if path.suffix == '.zip':
        with zipfile.ZipFile(path) as z:
            names=[n for n in z.namelist() if n.endswith('/results.csv') or n=='results.csv']
            if len(names)!=1: raise ValueError(f'Expected exactly one results.csv: {path}')
            with z.open(names[0]) as f: return pd.read_csv(f)
    return pd.read_csv(path)

def holm(p):
    p=np.asarray(p); order=np.argsort(p); out=np.empty(len(p)); out[order]=np.minimum(1,np.maximum.accumulate(p[order]*np.arange(len(p),0,-1))); return out

def main():
    p=argparse.ArgumentParser(description=__doc__); p.add_argument('--final',type=Path,required=True); p.add_argument('--tuned',type=Path,required=True); p.add_argument('--out',type=Path,required=True); a=p.parse_args()
    x,y=read(a.final),read(a.tuned)
    assert len(x)==800 and len(y)==100 and set(y.strategy)=={'fixed'}
    assert set(x.strategy)=={'default','random','holddown','runtime','runtime-corrected','pliant','fixed','adaptive'}
    assert set(x.min_improvement)=={.03} and set(y.min_improvement)=={.01}
    y=y.assign(strategy='fixed-tuned'); d=pd.concat([x,y],ignore_index=True)
    assert not d.duplicated(['strategy','devices','seed']).any()
    assert set(d.devices)=={10,30,40,60,100} and set(d.seed)==set(range(101,121))
    assert (d.groupby(['strategy','devices']).size()==20).all()
    assert (d.balance_bytes==0).all() and (d.stuck_bytes==0).all() and (d.processing_ratio==100).all()
    assert set(d.activation_ratio)=={.9} and set(d.transfer_divider)=={2.}
    d['completion_minutes']=d.last_application_action_ms/60000
    assert np.isfinite(d[METRICS]).all().all()
    a.out.mkdir(parents=True,exist_ok=True)
    summary=d.groupby(['strategy','devices'])[METRICS].agg(['mean','std','median','min','max']); summary.columns=['_'.join(c) for c in summary.columns]; summary.reset_index().to_csv(a.out/'final_benchmark_summary.csv',index=False)
    rows=[]
    for n,g in d.groupby('devices'):
        wide=g.pivot(index='seed',columns='strategy',values='completion_minutes')
        for ref in sorted(set(wide.columns)-{'adaptive'}):
            delta=wide[ref]-wide.adaptive; count=len(delta); mean=delta.mean(); se=delta.std(ddof=1)/np.sqrt(count); margin=stats.t.ppf(.975,count-1)*se
            pt=1. if (delta==0).all() else (0. if se==0 else stats.ttest_1samp(delta,0).pvalue)
            nonzero=delta[delta!=0]; sign_p=stats.binomtest(int((nonzero>0).sum()),len(nonzero),.5).pvalue if len(nonzero) else 1.
            rows.append(dict(devices=n,reference=ref,n=count,reference_mean_min=wide[ref].mean(),adaptive_mean_min=wide.adaptive.mean(),mean_paired_saving_min=mean,relative_saving_pct=100*mean/wide[ref].mean(),ci95_low_min=mean-margin,ci95_high_min=mean+margin,p_paired_t=pt,adaptive_wins=int((delta>0).sum()),ties=int((delta==0).sum()),adaptive_losses=int((delta<0).sum()),p_sign=sign_p,shapiro_p=stats.shapiro(delta).pvalue if se>0 else np.nan))
    r=pd.DataFrame(rows); r['p_holm_all_40']=holm(r.p_paired_t); r['p_holm_within_reference_5']=r.groupby('reference').p_paired_t.transform(holm); r['p_sign_holm_all_40']=holm(r.p_sign); r.to_csv(a.out/'final_paired_comparisons.csv',index=False); d.to_csv(a.out/'final_runs.csv',index=False)
    print(f'{len(d)} runs, {len(summary)} groups, {len(r)} paired comparisons')
if __name__=='__main__': main()
