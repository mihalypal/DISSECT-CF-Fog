# Experimental results

## Method

Eight strategies, five device counts (10, 30, 40, 60, 100), 20 held-out seeds (101–120), plus 100 runs of Fixed at threshold 0.01. Common threshold 0.03; activation 0.9; divider 2.0. Calibration used seed 42 and seeds 1–10. All 900 CSV records report 100% processing and zero stuck bytes/accounting residual. Completion means last application action; energy and cost are simulated.

## Mean completion time (minutes)

| Strategy | 10 | 30 | 40 | 60 | 100 |
|---|---:|---:|---:|---:|---:|
| adaptive | 623.31 | 624.02 | 657.24 | 988.50 | 1881.21 |
| default | 623.20 | 1034.95 | 1358.92 | 2007.91 | 3306.87 |
| fixed | 623.20 | 624.03 | 688.58 | 1103.58 | 2248.55 |
| fixed-tuned | 623.28 | 624.10 | 681.41 | 1027.05 | 1976.93 |
| holddown | 623.24 | 623.97 | 788.15 | 1155.23 | 1885.90 |
| pliant | 623.40 | 624.20 | 629.31 | 1596.85 | 3141.13 |
| random | 623.35 | 624.35 | 625.74 | 1628.22 | 3782.71 |
| runtime | 623.20 | 624.14 | 624.79 | 1629.12 | 3656.50 |
| runtime-corrected | 623.40 | 773.94 | 993.13 | 1459.89 | 2487.73 |

## Main findings

Adaptive has the lowest mean completion time and energy at 60 and 100 devices. Against Fixed (0.03), mean time reductions are 10.43% and 16.34%; against Fixed (0.01), 3.75% and 4.84%. At 100 devices HoldDown has similar mean completion time and lower cost but roughly 416× cumulative traffic, versus 2.41× for Adaptive. Adaptive is not uniformly optimal.

## Paired inference

| Reference | Devices | Mean saving (min) | Holm within reference | Holm all 40 | Shapiro p | Sign Holm all 40 |
|---|---:|---:|---:|---:|---:|---:|
| fixed | 10 | -0.11 | 0.6598 | 1 | 2.693e-09 | 1 |
| fixed-tuned | 10 | -0.03 | 1 | 1 | 1.633e-07 | 1 |
| fixed | 30 | 0.01 | 0.8674 | 1 | 4.666e-06 | 1 |
| fixed-tuned | 30 | 0.08 | 0.786 | 1 | 1.205e-05 | 1 |
| fixed | 40 | 31.35 | 2.249e-05 | 9.895e-05 | 0.1518 | 7.629e-05 |
| fixed-tuned | 40 | 24.17 | 0.0006292 | 0.002517 | 0.00242 | 0.001081 |
| fixed | 60 | 115.07 | 0.0314 | 0.157 | 0.0006947 | 0.7036 |
| fixed-tuned | 60 | 38.54 | 0.7571 | 1 | 0.1109 | 0.7036 |
| fixed | 100 | 367.34 | 0.0314 | 0.1492 | 0.9969 | 0.2245 |
| fixed-tuned | 100 | 95.71 | 1 | 1 | 0.1052 | 1 |

The global Holm family is a conservative sensitivity analysis; only the 40-device Fixed comparisons remain significant within these two references under both global paired t and sign tests. The 60-device Fixed differences show evidence against normality; the sign test tests direction, not mean equality. Individual confidence intervals are unadjusted. No claim of equivalence or universal superiority.

## Limitations

One topology; model-dependent energy and cost; seed pairing does not guarantee identical RNG consumption; task allocation counters are not direct evidence of completion; exploratory calibration and stress tests must remain separate from held-out evaluation. Trace instrumentation is pending local compilation. Extreme device counts may exceed the fixed infrastructure or simulator resources.

## Final diagnostic and scalability evidence

The 45 diagnostic runs (five strategies, 30/60/100 devices, seeds 42/101/102) recorded 81,154 completed transfers, with zero failed or unresolved transfers and zero byte discrepancies. Reverse-direction events within 60,000 simulated ms were observed for RuntimeAwareCorrected (27,883/31,239), HoldDown (19,835/30,680) and Pliant (2,620/16,142), but not Fixed or Adaptive in these runs. This establishes directional recurrence, not byte-level provenance. Pliant self-target selections resulted in completed self-transfers; the effect of removing them was not measured.

The exploratory stress campaign completed 29 of 30 attempts (27 runs at 250/500/1,000 devices, one each at 5,000/10,000). The initial 10,000-device attempt hit the 256 MB log limit; the retry with a 1,024 MB limit completed. All successful CSV rows report zero stuck bytes and zero accounting residual. Stage 1 and 5,000 used JAR SHA-256 `824f23563e3e35d19511581dd748ce51df3a2ddafef10637cc3f001b9c0ced33`; the 10,000 retry used `03c50555638d97ae11f9439e17e571fddcd0ebd77ed4e2e99bb8f1ec142da683` (see metadata for authoritative hash). Tracing was disabled. The retry used a rebuilt JAR after instrumentation; do not treat it as a strictly identical binary comparison.

At 250/500/1,000 devices Adaptive mean completion times were 3.374/10.948/15.849 days versus Fixed 4.612/11.534/22.728 days (n=3). Adaptive mean traffic amplification reached 8.486/17.420/56.071. The single 5,000 and 10,000 device Adaptive runs reported 150.449 and 149.531 simulated days, respectively, and 82.758 and 585.963 cumulative traffic amplification. The slight decrease in completion time is an observation requiring investigation, not evidence of improved scaling. No peak memory measurement was performed; the 4g heap is a limit. The fixed infrastructure and small sample preclude generalization.
