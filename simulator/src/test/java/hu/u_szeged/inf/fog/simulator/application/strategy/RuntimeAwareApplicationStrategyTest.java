package hu.u_szeged.inf.fog.simulator.application.strategy;

import hu.u_szeged.inf.fog.simulator.application.Application;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class RuntimeAwareApplicationStrategyTest {
    private static final class Recorder extends RuntimeAwareApplicationStrategy {
        Application chosen;
        long bytes;
        Recorder() { super(0.9, 2.0); }
        @Override protected void startDataTranfer(Application target, long amount) {
            chosen = target;
            bytes = amount;
        }
    }
    private void check(double loadA, double loadB, int latA, int latB,
                       boolean reverse, boolean expectedA) {
        Recorder r = new Recorder();
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(
                r, loadA, loadB, latA, latB, true, reverse)) {
            r.findApplication(250);
            assertSame(expectedA ? f.appA : f.appB, r.chosen);
            assertEquals(250L, r.bytes);
        }
    }
    @Test void rt01Tradeoff() { check(40, 20, 20, 150, false, false); }
    @Test void rt02BothImprove() { check(40, 20, 150, 20, false, false); }
    @Test void rt03FirstDominates() { check(20, 40, 20, 150, false, true); }
    @Test void rt04EqualLoad() { check(40, 40, 150, 20, false, true); }
    @Test void rt05EqualLatency() { check(40, 20, 50, 50, false, false); }
    @Test void rt08ReverseTradeoff() { check(40, 20, 20, 150, true, false); }
    @Test void rt06NoCandidates() {
        Recorder r = new Recorder();
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 40, 20, 20, 150, true, false)) {
            f.source.neighbors.clear();
            r.findApplication(250);
            assertNull(r.chosen);
        }
    }
    @Test void rt07MissingInterCandidateLink() {
        Recorder r = new Recorder();
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 40, 20, 150, 20, false, false)) {
            // Both candidates are reachable from S; they need not be connected to each other.
            assertThrows(NullPointerException.class, () -> r.findApplication(250));
            assertNull(r.chosen);
        }
    }
}
