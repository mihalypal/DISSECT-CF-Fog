#!/usr/bin/env python3
"""Sequential, fresh-JVM benchmark runner. Python 3.8+, standard library only."""
import argparse
import csv
import itertools
import json
import math
import subprocess
import sys
import time
from pathlib import Path

MAIN = 'hu.u_szeged.inf.fog.simulator.demo.simple.AdaptiveOffloadingSimulation'
STRATEGIES = ('default', 'random', 'holddown', 'runtime', 'runtime-corrected', 'fixed', 'adaptive', 'pliant', 'pushup')
REQUIRED = {'strategy', 'devices', 'seed', 'activation_ratio', 'transfer_divider', 'min_improvement',
            'generated_bytes', 'processed_bytes', 'local_bytes', 'stuck_bytes', 'offloaded_bytes',
            'network_time_ms', 'last_application_action_ms', 'cost', 'energy_kwh'}


def parse_result(log, expected):
    headers, records, completed = [], [], False
    with log.open(encoding='utf-8', errors='replace') as stream:
        for line in stream:
            x = line.rstrip('\r\n')
            if x.startswith('CSV_HEADER,'): headers.append(x[len('CSV_HEADER,'):])
            if x.startswith('CSV_RESULT,'): records.append(x[len('CSV_RESULT,'):])
            if x == '=== SIMULATION COMPLETED ===': completed = True
    if len(headers) != 1 or len(records) != 1 or not completed:
        raise ValueError('Missing or duplicated CSV header/result or completion marker')
    header, values = list(csv.reader(headers + records))
    if len(header) != len(values) or len(set(header)) != len(header) or not REQUIRED <= set(header):
        raise ValueError('Invalid CSV schema')
    row = dict(zip(header, values))
    for key, value in expected.items():
        if key == 'strategy':
            if row[key] != value:
                raise ValueError('Unexpected strategy label')
        elif key in ('devices', 'seed'):
            if int(row[key]) != value:
                raise ValueError('Unexpected ' + key)
        elif not math.isclose(float(row[key]), value, rel_tol=0, abs_tol=0.000050001):
            raise ValueError('Unexpected ' + key)
    balance = int(row['generated_bytes']) - sum(int(row[k]) for k in ('processed_bytes', 'local_bytes', 'stuck_bytes'))
    row['balance_bytes'] = str(balance)
    generated = int(row['generated_bytes'])
    row['traffic_amplification'] = str(int(row['offloaded_bytes']) / generated) if generated else ''
    return row


def capture(command, cwd):
    try:
        p = subprocess.run(command, cwd=str(cwd), stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                           text=True, encoding='utf-8', errors='replace', timeout=20)
        return {'returncode': p.returncode, 'output': p.stdout.strip()}
    except (OSError, subprocess.TimeoutExpired) as exc:
        return {'error': str(exc)}


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--strategies', nargs='+', choices=STRATEGIES, default=list(STRATEGIES[:7]))
    p.add_argument('--devices', nargs='+', type=int, default=[10, 30, 60])
    p.add_argument('--seeds', nargs='+', type=int, default=[42])
    p.add_argument('--activation-ratios', nargs='+', type=float, default=[0.9])
    p.add_argument('--transfer-dividers', nargs='+', type=float, default=[2.0])
    p.add_argument('--thresholds', nargs='+', type=float, default=[0.03])
    p.add_argument('--timeout', type=float, default=120.0, help='Wall-clock timeout per JVM in seconds')
    p.add_argument('--java', default='java')
    p.add_argument('--heap', default=None, help='JVM heap limit e.g. 4g')
    p.add_argument('--trace', action='store_true')
    p.add_argument('--max-log-mb', type=float, default=512, help='Approximate per-run disk limit, decimal MB')
    p.add_argument('--simulator', type=Path, default=Path(__file__).resolve().parents[1])
    p.add_argument('--jar', type=Path, default=Path('target/dissect-cf-fog-1.0.0-SNAPSHOT-jar-with-dependencies.jar'))
    p.add_argument('--out', type=Path, required=True, help='New output directory, relative to current directory')
    p.add_argument('--dry-run', action='store_true')
    a = p.parse_args()
    if any(n <= 0 for n in a.devices) or any(not -(2**63) <= s < 2**63 for s in a.seeds):
        p.error('Positive device counts and signed 64-bit seeds required')
    if any(not math.isfinite(x) or x < 0 for x in a.activation_ratios) or any(not math.isfinite(x) or x < 1 for x in a.transfer_dividers) or any(not math.isfinite(x) or not 0 <= x <= 1 for x in a.thresholds) or not math.isfinite(a.timeout) or a.timeout <= 0:
        p.error('Invalid numeric parameter')
    if not math.isfinite(a.max_log_mb) or a.max_log_mb <= 0:
        p.error('Positive log limit required')
    sim = a.simulator.resolve()
    jar = (sim / a.jar).resolve()
    configs = list(dict.fromkeys(itertools.product(a.strategies, a.devices, a.seeds, a.activation_ratios, a.transfer_dividers, a.thresholds)))
    print(f'{len(configs)} configurations')
    if a.dry_run:
        for config in configs:
            print(*config)
        return 0
    if not jar.is_file():
        p.error(f'JAR not found: {jar}; build the simulator first')
    dest = a.out.resolve()
    try:
        dest.mkdir(parents=True, exist_ok=False)
    except FileExistsError:
        p.error(f'Output directory already exists: {dest}; choose a new directory')
    (dest / 'logs').mkdir()
    import hashlib
    h = hashlib.sha256()
    with jar.open('rb') as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b''):
            h.update(chunk)
    metadata = {'arguments': vars(a), 'jar': str(jar), 'jar_sha256': h.hexdigest(),
                'java_version': capture([a.java, '-version'], sim),
                'git_revision': capture(['git', 'rev-parse', 'HEAD'], sim),
                'git_status': capture(['git', 'status', '--short'], sim), 'planned_runs': len(configs)}
    (dest / 'metadata.json').write_text(json.dumps(metadata, indent=2, default=str), encoding='utf-8')
    failures = 0
    schema = None
    with (dest / 'manifest.csv').open('w', newline='', encoding='utf-8') as mf, (dest / 'results.csv').open('w', newline='', encoding='utf-8') as rf:
        fields = ['strategy', 'devices', 'seed', 'activation_ratio', 'transfer_divider', 'min_improvement']
        manifest = csv.DictWriter(mf, fieldnames=['run_id'] + fields + ['status', 'returncode', 'elapsed_s', 'log', 'error'])
        manifest.writeheader()
        for i, config in enumerate(configs, 1):
            expected = dict(zip(fields, config))
            log = dest / 'logs' / f'run_{i:05d}.txt'
            cmd = [a.java] + (['-Xmx'+a.heap] if a.heap else []) + (['-Doffloading.trace=true'] if a.trace else []) + ['-cp', str(jar), MAIN] + [str(v) for v in config]
            started = time.monotonic()
            code = ''
            status, error = 'OK', ''
            try:
                with log.open('wb') as stream:
                    with subprocess.Popen(cmd, cwd=str(sim), stdout=stream, stderr=subprocess.STDOUT) as proc:
                        try:
                            while proc.poll() is None:
                                if time.monotonic()-started > a.timeout:
                                    raise subprocess.TimeoutExpired(cmd, a.timeout)
                                if log.stat().st_size > a.max_log_mb*1_000_000:
                                    raise ValueError('LOG_LIMIT: approximate log size cap exceeded')
                                time.sleep(0.1)
                            code = proc.returncode
                        finally:
                            if proc.poll() is None:
                                proc.kill(); proc.wait()
                if log.stat().st_size > a.max_log_mb*1_000_000:
                    raise ValueError('LOG_LIMIT: log size cap exceeded')
                if code != 0:
                    raise ValueError(f'Java exited with {code}')
                row = parse_result(log, expected)
                if schema is not None and list(row) != schema:
                    raise ValueError('CSV schema differs from earlier runs')
                if schema is None:
                    schema = list(row)
                    writer = csv.DictWriter(rf, fieldnames=schema)
                    writer.writeheader()
                writer.writerow(row)
                rf.flush()
                if int(row['balance_bytes']) != 0:
                    status, error = 'ACCOUNTING_MISMATCH', 'Nonzero byte balance; result retained for investigation'
            except subprocess.TimeoutExpired:
                status, error = 'TIMEOUT', 'Wall-clock timeout'
            except (OSError, ValueError, KeyError) as exc:
                status, error = ('LOG_LIMIT' if str(exc).startswith('LOG_LIMIT:') else 'FAILED'), str(exc)
            if status != 'OK':
                failures += 1
            manifest.writerow(dict(expected, run_id=i, status=status, returncode=code,
                                   elapsed_s=f'{time.monotonic()-started:.3f}', log=str(log.relative_to(dest)), error=error))
            mf.flush()
            print(f'[{i}/{len(configs)}] {config[0]} devices={config[1]} seed={config[2]}: {status}', flush=True)
    print(f'Completed: {len(configs)-failures}/{len(configs)} without detected errors. Results: {dest}')
    return int(failures > 0)


if __name__ == '__main__':
    sys.exit(main())
