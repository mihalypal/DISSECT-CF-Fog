# RuntimeAware validation package
Copy the package contents into the repository root, replacing only the two Markdown files. Do not modify the original RuntimeAware class. The tests use the real XML loader but intercept data transfer, and do not run the event loop. Run these tests in isolated Maven forks (one JVM per test class) to avoid affecting unrelated simulator tests through static state.

```bash
cd "$(git rev-parse --show-toplevel)/simulator"
mvn test '-Dtest=RuntimeAwareApplicationStrategyTest,RuntimeAwareCorrectedApplicationStrategyTest' -DreuseForks=false > runtimeaware_tests.txt 2>&1
```

Expected: 8 tests per class, 16 total. Original tests characterize current behavior including the expected NPE in RT07; corrected tests assert source-relative behavior. Test results are not yet known.

After validation, add this switch case in `AdaptiveOffloadingSimulation.createStrategy`, immediately after the existing runtime case, without changing any other code:

```java
case "runtime-corrected":
    return new RuntimeAwareCorrectedApplicationStrategy(activationRatio, transferDivider);
```

The existing wildcard strategy import covers the new class. Build with `mvn clean package '-Dtest=*,!FeatureManagerTest' -DreuseForks=false` (or isolate the new tests and use `-DskipTests` for packaging if unrelated test interactions appear; document any failure). Run the existing benchmark entry point with `runtime-corrected 10 42 0.9 2.0 0.03` and compare against `runtime` with identical parameters. Do not claim a performance improvement before running the experiments.
