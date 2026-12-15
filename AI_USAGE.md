# AI Usage Documentation

## 1. Project Information

- Project: Adaptive Workload- and Latency-Aware Offloading Strategy for IoT–Fog–Cloud Environments
- Simulator: DISSECT-CF-Fog
- Course: Simulation of IoT–Cloud Systems (IoT-Felhő rendszerek szimulációja)
- Development branch: `feature/adaptive-offloading`
- Date of documented activities: 2026-12-15

## 2. AI Tool and Model

- Provider: OpenAI
- Tool: ChatGPT
- Model: GPT-6.2 (as identified in the conversation)
- Exact model build/version identifier: not exposed in the conversation

AI assistance was used for source-code analysis, algorithm design, initial code generation, debugging guidance, experimental planning, interpretation of experimental output, and technical documentation. The author executed the builds and simulations locally. AI-generated code and interpretations require author review.

## 3. User Prompts and AI-Assisted Activities

The formal prompts below are consolidated English reformulations of the actual Hungarian dialogue, not verbatim historical prompts. The conversation transcript contains the full interaction history; this document does not claim to reproduce every message.

### 3.1. Simulator Analysis and Development Setup

Analyze the existing DISSECT-CF-Fog simulator, focusing on its application-level offloading strategies, architectural components, extension points, build configuration, and available simulation examples. Identify relevant decision-making criteria, potential implementation issues, and appropriate baseline strategies for a controlled evaluation of an adaptive offloading approach. Provide practical guidance for setting up the development environment, building the simulator, and preserving the original implementation.

**AI contribution:** Source-code interpretation, Java/Maven setup guidance, identification of extension points and preliminary issue hypotheses. The author forked and cloned the repository, configured the development environment, and executed the original build and example scenario.

### 3.2. Adaptive Multi-Criteria Offloading Strategy

Based on the analysis of the existing application-level offloading strategies and the core architectural components of the DISSECT-CF-Fog simulator, design and implement an adaptive multi-criteria application offloading strategy for distributed IoT–Fog–Cloud environments.

The proposed strategy should consider CPU resource allocation, network latency, application backlog, and ongoing incoming data transfers. It should dynamically adjust the relative importance of these criteria according to current workload conditions and incorporate a configurable minimum improvement threshold to reduce unnecessary data transfers.

The implementation should extend the existing `ApplicationStrategy` abstract class and reuse the simulator's built-in data transfer mechanisms without unnecessary modifications to the original source code. Provide the complete Java implementation and explain its algorithm, assumptions, and integration steps.

**AI contribution:** Initial implementation of `AdaptiveApplicationStrategy.java`, normalization and weighting rules, candidate selection, decision counters, and integration instructions. Initial weights, workload thresholds, normalization reference values, and improvement threshold were AI-proposed heuristics, not empirically optimized parameters. The author integrated and executed the implementation.

### 3.3. Configurable Benchmark Scenario

Develop a configurable simulation scenario that enables reproducible comparison between the proposed fixed-weight and adaptive strategies and the existing application offloading approaches under different workloads. Support configurable random seeds, device counts, activation ratios, transfer dividers, and minimum improvement thresholds. Provide human-readable and machine-readable performance metrics, together with build commands, execution commands, and a procedure for collecting experimental results.

**AI contribution:** Initial implementation of `AdaptiveOffloadingSimulation.java`, static device placement, deliberately uneven workload distribution, strategy selection, precise console metrics, CSV output, and Bash commands for a six-strategy benchmark.

### 3.4. Baseline Issue Identification and Repeatability

Investigate whether the potential defects, algorithmic limitations, and reporting inaccuracies identified in the original simulator can be reproduced. Distinguish genuine defects from configuration-dependent behavior and expected consequences of integer unit conversions. Repeat the original simulation in separate JVM processes and execute the failing FeatureManagerTest in isolation. Summarize the observed results without treating repeated default initialization as independent random trials.

**AI contribution:** Issue classification B01–B09, repeatability experiment design, Bash execution and log extraction commands, interpretation of results, and initial `BUG_ANALYSIS.md` documentation.

### 3.5. Controlled Mobility and Coverage Validation

Document the identified potential defects, algorithmic limitations, and reporting inaccuracies in the original DISSECT-CF-Fog simulator using the available source code and repeated experimental results.

Develop a configurable validation scenario based on the original FogSimulationExample to investigate the influence of device mobility, network coverage, and random initialization on untransmitted IoT data.

Preserve the original infrastructure, workload configuration, device types, and application offloading strategy wherever possible. Introduce configurable random seeds, mobility modes, coverage settings, and precise machine-readable performance metrics. Ensure that confirmed findings are clearly distinguished from unverified hypotheses and configuration-dependent behavior.

**AI contribution:** Initial `FogSimulationValidation.java` implementation and experiment design: mobile/static devices, 50/500 km fog coverage, paired seeds 1–30, and five identical seed-42 repeats. An independent initial-position RNG was introduced to preserve paired initial locations; therefore the scenario is a controlled derivative rather than an exact replay of the original random stream. The author compiled and executed the scenarios locally.

### 3.6. Validation Results and Documentation Update

Verify run completeness, byte-accounting consistency, fixed-seed repeatability, and the effect of mobility and coverage on untransmitted IoT data and negative action-time differences. Report descriptive statistics and limitations without claiming that configuration-dependent behavior establishes a software defect.

**AI contribution:** Parsed the uploaded `validation_v1.zip` CSV result lines, compared the four configurations and repeated seed-42 runs, and prepared this  documentation.

### 3.7. RuntimeAware Characterization and Corrected Baseline

Design and implement targeted behavioral tests for the original RuntimeAwareApplicationStrategy to investigate whether its latency lookup uses the correct source-relative network distances. Construct controlled test scenarios with predefined resource allocation levels, network latencies, candidate ordering, and incomplete network topology. Invoke the original decision-making method and intercept the data transfer operation to observe the selected destination without initiating an actual transfer.

Develop a separate corrected implementation that compares candidate latencies relative to the source computing appliance while retaining the original strict conjunction of load and latency criteria. Distinguish the latency correction from additional defensive handling of missing latency information and empty application lists. Preserve the original strategy as an unchanged reference implementation.

Provide characterization tests for the original behavior, corresponding tests for the corrected implementation, integration instructions for the existing benchmark scenario, and a controlled comparison procedure under different workloads. Update the issue register and AI usage documentation using the available validation results, without presenting predicted test outcomes as experimentally verified findings.

**AI contribution:** Draft implementation of `RuntimeAwareCorrectedApplicationStrategy.java`, a shared test fixture, and two JUnit test classes containing eight tests each. The AI also supplied Maven execution commands, benchmark integration instructions, a proposed six-run comparison using 10, 30 and 60 devices with seed 42, and updated technical documentation. The supplied validation CSV was used to cross-check the preceding mobility and coverage analysis. The author subsequently compiled and executed all sixteen tests successfully. An initial benchmark integration error mapped both strategy labels to the original implementation; the author corrected the mapping and repeated all six configurations. Only the V2 comparison is valid.

### 3.8. RuntimeAware Results, Pliant Characterization and Adaptive Validation

Analyze the completed RuntimeAware characterization tests and the corrected benchmark results. Document the invalid initial strategy mapping separately from the valid comparison. Identify excessive cumulative inter-application transfers as an observable performance limitation and distinguish this observation from an unverified oscillation mechanism.

Implement targeted tests of the existing Pliant strategy to evaluate latency sensitivity with paired random seeds and to detect whether the source application can be passed to the transfer method. Develop decision-level tests for the proposed fixed and adaptive strategies, covering acceptance, rejection, candidate validity and configurable improvement thresholds. Reuse the existing controlled test fixture without modifying original simulator algorithms.

Provide a configurable Python experiment runner that preserves raw logs, records run parameters and failures, checks completion markers and CSV consistency, and exports comparable results for workload calibration and later multi-seed evaluation.

**AI contribution:** Analysis of the six V2 benchmark measurements and successful RuntimeAware test log; draft implementation of `PliantApplicationStrategyTest.java`, `AdaptiveApplicationStrategyTest.java`, `run_experiments.py`, and execution documentation. The author subsequently executed all 11 tests successfully. The runner was syntax-checked and exercised with a synthetic process, not the full simulator. The excessive transfer volume is measured; repeated transfer of specific data and oscillation paths have not yet been traced.

### 3.9. Final Benchmark Analysis, Diagnostic Tracing and Scalability

Analyze the completed workload and threshold calibration experiments and evaluate the final held-out multi-seed benchmark. Implement reproducible descriptive statistics, paired completion-time comparisons with multiple-testing corrections, distribution diagnostics and a nonparametric sensitivity check. Generate presentation-ready PNG and SVG charts. Add opt-in transfer tracing without changing the existing decision logic, and provide a guarded experiment runner for exploratory extreme workloads up to 10,000 devices. Distinguish reverse-direction flows from verified data lineage and preserve unsuccessful runs.

**AI contribution:** Recomputed summaries and paired comparisons from the supplied 800-run and 100-run archives; added Shapiro–Wilk and exact sign tests, generated six chart pairs, drafted the optional Java logger, guarded patch and diagnostic analysis scripts, and proposed the staged stress protocol. Java compilation and real trace/stress execution remain pending local validation. The final benchmark was performed by the author before the instrumentation change.

### 3.10. Diagnostic and Extreme Workload Results

Analyze the completed event-level and extreme workload experiments, document successful and failed attempts, and generate reproducible presentation figures while distinguishing exploratory observations from held-out benchmark inference.

AI contribution: aggregated the supplied CSV records, checked manifests and accounting, generated scaling and diagnostic figures, and documented the rebuilt JAR limitation. The user executed the simulations.

## 4. AI-Assisted Files and Other Contributions

| File or component | AI contribution |
|---|---|
| `simulator/src/main/java/hu/u_szeged/inf/fog/simulator/application/strategy/AdaptiveApplicationStrategy.java` | Initial algorithm design and complete draft implementation |
| `simulator/src/main/java/hu/u_szeged/inf/fog/simulator/demo/simple/AdaptiveOffloadingSimulation.java` | Initial benchmark scenario and CSV reporting implementation |
| `simulator/src/main/java/hu/u_szeged/inf/fog/simulator/demo/simple/FogSimulationValidation.java` | Controlled baseline validation scenario derived from the original example |
| `simulator/src/main/java/hu/u_szeged/inf/fog/simulator/application/strategy/RuntimeAwareCorrectedApplicationStrategy.java` | Draft source-relative latency correction with defensive candidate handling |
| `simulator/src/test/java/hu/u_szeged/inf/fog/simulator/application/strategy/RuntimeAwareTestFixture.java` | Shared controlled test fixture and destination capture |
| `simulator/src/test/java/hu/u_szeged/inf/fog/simulator/application/strategy/RuntimeAwareApplicationStrategyTest.java` | Eight characterization tests of the original strategy |
| `simulator/src/test/java/hu/u_szeged/inf/fog/simulator/application/strategy/RuntimeAwareCorrectedApplicationStrategyTest.java` | Eight tests of the corrected strategy |
| `simulator/src/test/java/hu/u_szeged/inf/fog/simulator/application/strategy/PliantApplicationStrategyTest.java` | Draft paired-seed latency and self-target characterization tests |
| `simulator/src/test/java/hu/u_szeged/inf/fog/simulator/application/strategy/AdaptiveApplicationStrategyTest.java` | Draft fixed/adaptive decision tests |
| `simulator/experiments/run_experiments.py` | Configurable experiment execution, validation and CSV export |
| `README_EXPERIMENTS.md` | Test and pilot benchmark instructions |
| `README_RUNTIMEAWARE.md` | Build, testing and benchmark integration instructions |
| `BUG_ANALYSIS.md` | Issue register, evidence summary, validation methodology and RuntimeAware investigation update |
| `AI_USAGE.md` | AI usage documentation and consolidated prompt descriptions |
| Build and experiment commands | Maven, Java and Bash command generation, log extraction and CSV collection guidance |
| Experimental analysis | Interpretation and descriptive statistics derived from author-generated logs |

Original simulator classes and algorithms remain unchanged as baselines. The corrected strategy and its tests were generated as separate files. The RuntimeAware tests were subsequently validated by the author. The Pliant and Adaptive tests subsequently passed locally. The benchmark integration was performed locally by the author.

Additional V4 files: `OffloadingEventLogger.java`, `apply_trace_patch.py`, `run_experiments_v4.py`, `analyze_offloading_events.py`, `analyze_results.py`, `plot_results.py`, `EXPERIMENTAL_RESULTS.md`, and `README_V4.md`. The optional patch changes only instrumentation in the shared transfer method, not decision logic.

## 5. Experimental Validation Status

| Activity | Observed status |
|---|---|
| Original simulator build | Successful with `FeatureManagerTest` excluded |
| Initial six-strategy benchmark | Six completed configurations, 10 devices, seed 42; all report 100% data accounting as processed |
| Original scenario repeatability | 20 default-initialization runs; reported stuck fraction 40% in each |
| Isolated FeatureManagerTest | Five repeated failures with the same null SQLite manager exception |
| Controlled validation | 120 completed runs, 30 seeds per mobility/coverage configuration |
| Fixed-seed validation repeatability | Five seed-42 mobile/original runs, identical exported simulation metrics excluding wall-clock runtime |
| Reported byte balance | Zero in all 120 factorial runs and five repeat runs |
| RuntimeAware original and corrected strategy tests | 16/16 passed locally, zero failures or errors |
| RuntimeAware corrected baseline comparison | Six V2 runs completed (10, 30, 60 devices; seed 42); V1 invalid due to strategy mapping |
| Pliant targeted tests | 3/3 passed locally |
| Adaptive unit tests and multi-workload benchmark | 8/8 passed locally; 24 pilot runs completed |

The author completed 64 workload calibration, 20 initial threshold, 300 multi-seed threshold and 900 final evaluation runs. V4 analysis and plots were executed on supplied final CSVs. The stress and diagnostic experiments are planned, not completed.

The controlled validation results show mean stuck fractions of 22.478575% (mobile/original), 23.666667% (static/original), and 0% in both wide-coverage configurations. These findings are limited to the tested scenarios and seeds. They support coverage dependence but do not establish a general absence of software defects. The signed difference between the last application and device actions is not automatically a valid nonnegative timeout metric.

## 6. Known Limitations and Responsible Use

- AI-generated Java drafts were initially produced from supplied source excerpts; the AI did not independently compile the complete repository. Local execution evidence was subsequently supplied by the author.
- The RuntimeAware corrected strategy and test fixture passed the local tests. The Pliant and Adaptive tests passed locally. Characterization tests are intended to capture existing behavior, including suspected defects; passing them does not establish algorithmic correctness. The corrected strategy retains the original strict comparison and adds defensive candidate handling, which must be distinguished from the latency correction when interpreting results.
- The adaptive algorithm uses heuristic weights and thresholds. Its superiority and scientific novelty have not been established.
- CPU resource allocation is not necessarily equivalent to measured CPU utilization.
- `Application.processedData` is incremented at task allocation; byte accounting alone does not establish that all scheduled computations completed.
- Repeated default initialization must not be interpreted as independent random sampling.
- Equal seeds do not necessarily imply identical random-event streams across different strategies or mobility modes.
- The 500 km coverage configuration is a diagnostic control, not a practical deployment recommendation.
- B01 and B10 were reproduced by targeted tests; B02 is a demonstrated policy limitation, not necessarily a defect; B03 is supported by paired-seed characterization tests. B11 is observed cumulative traffic amplification, not proven ping-pong of individual data. B05–B06 are reporting precision limitations; B07 is configuration-dependent behavior; B08 is a reproduced test failure with root cause still to be investigated; B09 is a dependency issue.
- The original failing `FeatureManagerTest` is excluded from experimental packaging, not silently treated as passing.
- The author is responsible for reviewing the code, validating experimental methodology, interpreting the results, and verifying all submitted documentation.

## 7. Reproducibility Records

Preserve the original and modified source revisions, local Java and Maven versions, exact commands, input configurations, raw output logs, CSV results, and the AI conversation transcript alongside the project documentation as appropriate. The calibration and final benchmark revision is recorded in the supplied metadata; record the new diagnostic revision locally. Keep this file updated when further AI-assisted code, tests, analysis, or documentation are introduced.

## Final diagnostic and scalability evidence

The 45 diagnostic runs (five strategies, 30/60/100 devices, seeds 42/101/102) recorded 81,154 completed transfers, with zero failed or unresolved transfers and zero byte discrepancies. Reverse-direction events within 60,000 simulated ms were observed for RuntimeAwareCorrected (27,883/31,239), HoldDown (19,835/30,680) and Pliant (2,620/16,142), but not Fixed or Adaptive in these runs. This establishes directional recurrence, not byte-level provenance. Pliant self-target selections resulted in completed self-transfers; the effect of removing them was not measured.

The exploratory stress campaign completed 29 of 30 attempts (27 runs at 250/500/1,000 devices, one each at 5,000/10,000). The initial 10,000-device attempt hit the 256 MB log limit; the retry with a 1,024 MB limit completed. All successful CSV rows report zero stuck bytes and zero accounting residual. Stage 1 and 5,000 used JAR SHA-256 `824f23563e3e35d19511581dd748ce51df3a2ddafef10637cc3f001b9c0ced33`; the 10,000 retry used `03c50555638d97ae11f9439e17e571fddcd0ebd77ed4e2e99bb8f1ec142da683` (see metadata for authoritative hash). Tracing was disabled. The retry used a rebuilt JAR after instrumentation; do not treat it as a strictly identical binary comparison.

At 250/500/1,000 devices Adaptive mean completion times were 3.374/10.948/15.849 days versus Fixed 4.612/11.534/22.728 days (n=3). Adaptive mean traffic amplification reached 8.486/17.420/56.071. The single 5,000 and 10,000 device Adaptive runs reported 150.449 and 149.531 simulated days, respectively, and 82.758 and 585.963 cumulative traffic amplification. The slight decrease in completion time is an observation requiring investigation, not evidence of improved scaling. No peak memory measurement was performed; the 4g heap is a limit. The fixed infrastructure and small sample preclude generalization.
