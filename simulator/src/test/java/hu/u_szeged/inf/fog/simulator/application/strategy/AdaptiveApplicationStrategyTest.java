package hu.u_szeged.inf.fog.simulator.application.strategy;

import hu.u_szeged.inf.fog.simulator.application.Application;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Decision tests for the existing adaptive/fixed implementation. No real transfers. */
public class AdaptiveApplicationStrategyTest {
    private static final class Recorder extends AdaptiveApplicationStrategy {
        Application chosen;
        long bytes;
        int calls;
        Recorder(boolean adaptive, double threshold) { super(0.9, 2.0, adaptive, threshold); }
        @Override protected void startDataTranfer(Application target, long amount) {
            chosen = target;
            bytes = amount;
            calls++;
        }
    }

    private void acceptsBetterCandidate(boolean adaptive) {
        Recorder r = new Recorder(adaptive, 0.03);
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 0, 100, 1, 150, true, false)) {
            r.application.receivedData = 25000;
            f.appB.receivedData = 25000;
            r.findApplication(250);
            assertSame(f.appA, r.chosen);
            assertEquals(250L, r.bytes);
            assertEquals(1, r.calls);
            assertEquals(1L, r.getDecisionCount());
            assertEquals(1L, r.getAcceptedCount());
            assertEquals(0L, r.getRejectedCount());
        }
    }
    @Test void adaptiveAcceptsBetterCandidate() { acceptsBetterCandidate(true); }
    @Test void fixedAcceptsBetterCandidate() { acceptsBetterCandidate(false); }

    @Test void noCandidatesRejects() {
        Recorder r = new Recorder(true, 0.03);
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 0, 0, 1, 1, true, false)) {
            r.application.receivedData = 25000;
            f.source.neighbors.clear();
            r.findApplication(250);
            assertEquals(0, r.calls);
            assertEquals(1L, r.getRejectedCount());
        }
    }
    @Test void nonpositiveTransferRejected() {
        Recorder r = new Recorder(true, 0.03);
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 0, 0, 1, 1, true, false)) {
            r.application.receivedData = 25000;
            r.findApplication(0);
            r.findApplication(-1);
            assertEquals(0, r.calls);
            assertEquals(2L, r.getRejectedCount());
        }
    }
    @Test void oversizedTransferRejected() {
        Recorder r = new Recorder(true, 0.03);
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 0, 0, 1, 1, true, false)) {
            r.application.receivedData = 100;
            r.findApplication(101);
            assertEquals(0, r.calls);
            assertEquals(1L, r.getRejectedCount());
        }
    }
    @Test void strictImprovementThresholdRejects() {
        Recorder r = new Recorder(true, 1.0);
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 0, 0, 1, 1, true, false)) {
            r.application.receivedData = 25000;
            r.findApplication(250);
            assertEquals(0, r.calls);
            assertEquals(1L, r.getRejectedCount());
        }
    }
    @Test void worseDestinationsRejected() {
        Recorder r = new Recorder(true, 0.03);
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 100, 100, 500, 500, true, false)) {
            r.application.receivedData = 250;
            f.appA.receivedData = 25000;
            f.appB.receivedData = 25000;
            r.findApplication(250);
            assertEquals(0, r.calls);
            assertEquals(1L, r.getRejectedCount());
        }
    }
    @Test void missingSourceLatencySkipped() {
        Recorder r = new Recorder(true, 0.03);
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(r, 0, 100, 1, 500, true, false)) {
            r.application.receivedData = 25000;
            f.appB.receivedData = 25000;
            f.source.iaas.repositories.get(0).getLatencies().remove(f.a.iaas.repositories.get(0).getName());
            r.findApplication(250);
            assertNotSame(f.appA, r.chosen);
        }
    }
}
