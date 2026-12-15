# V4 — diagnostics and stress protocol

Extract at repository root. Existing Java strategy implementations and V3 runner are not overwritten. Markdown documents replace prior versions. Analysis CSVs and figures are already generated from the final benchmark.

## Stress tests before Java instrumentation

Use the existing final benchmark JAR. From `simulator/`:

```bash
python experiments/run_experiments_v4.py --strategies default fixed adaptive --devices 250 500 1000 --seeds 42 101 102 --timeout 120 --heap 4g --max-log-mb 256 --out experiments/stress_stage1
```

27 exploratory runs. Heap is a cap, not measured memory; choose a lower cap if host RAM is limited. For larger loads, only proceed after previous stage finishes with valid accounting and completion markers:

```bash
python experiments/run_experiments_v4.py --strategies adaptive --devices 5000 --seeds 42 --timeout 300 --heap 4g --max-log-mb 256 --out experiments/stress_5000
python experiments/run_experiments_v4.py --strategies adaptive --devices 10000 --seeds 42 --timeout 300 --heap 4g --max-log-mb 256 --out experiments/stress_10000
```

Do not treat timeouts or log limits as successful runs, nor discard them. Monitor free disk and memory. The log cap is approximate and per-run, not a total disk quota; simulator-generated files outside logs are not capped. Runtime is wall-clock and heap cap is not peak RSS. The runner is sequential. Avoid tracing extreme runs. If 1,000 or 5,000 fails, stop escalation. These tests are exploratory, not part of held-out inference. All use the existing topology and workload duration. No claim that 10,000 devices are supported until tested.

## Trace instrumentation

Commit existing changes first. From `simulator/`:

```bash
python experiments/apply_trace_patch.py
git diff -- src/main/java/hu/u_szeged/inf/fog/simulator/application/strategy/ApplicationStrategy.java
mvn clean package '-Dtest=*,!FeatureManagerTest' -DreuseForks=false
```

The patch refuses unexpected source bodies. `--revert` reverses only the exact patch. Trace is disabled unless `-Doffloading.trace=true` is set. Compare the same seed/configuration with trace off/on and compare all simulation metrics except wall-clock time, plus compare trace completed bytes to CSV offloaded bytes. Do not mix the new JAR with the original benchmark without identifying its hash.

```bash
python experiments/run_experiments_v4.py --strategies adaptive pliant holddown runtime-corrected fixed --devices 30 --seeds 42 --out experiments/trace_smoke_off
python experiments/run_experiments_v4.py --strategies adaptive pliant holddown runtime-corrected fixed --devices 30 --seeds 42 --trace --out experiments/trace_smoke_on
python experiments/analyze_offloading_events.py --input experiments/trace_smoke_on --out experiments/trace_smoke_analysis
```

If all match and trace byte differences/violations/unresolved counts are zero, run 45 diagnostic configurations:

```bash
python experiments/run_experiments_v4.py --strategies adaptive fixed pliant holddown runtime-corrected --devices 30 60 100 --seeds 42 101 102 --trace --timeout 120 --out experiments/trace_v1
python experiments/analyze_offloading_events.py --input experiments/trace_v1 --out experiments/trace_analysis_v1
```

The trace analyzer counts reverse-direction events within 60 simulated seconds, not the same payload. Self-target means the exact source application is the target. CPU is allocated resource percentage. START records pre-transfer state; COMPLETED records post-accounting state. Failed or truncated logs must not be used as complete observations.

## Reproduce charts and statistics

```bash
python -m pip install pandas scipy matplotlib
python experiments/analyze_results.py --final experiments/final_benchmark_v1/results.csv --tuned experiments/fixed_tuned_v1/results.csv --out experiments/analysis_v4
```

Use ZIP paths or paths to results.csv instead of directories in the above command (e.g. `experiments/final_benchmark_v1/results.csv`). Then:

```bash
python experiments/plot_results.py --analysis experiments/analysis_v4 --out experiments/figures_v4
```

The generated chart pairs are in `simulator/experiments/figures`. Analysis is completion-time focused; no significance claims for other metrics. Java changes are not compiled in the AI environment; validate locally.
