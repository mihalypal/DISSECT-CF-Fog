package hu.u_szeged.inf.fog.simulator.application.strategy;

import hu.mta.sztaki.lpds.cloud.simulator.util.SeedSyncer;
import hu.u_szeged.inf.fog.simulator.application.Application;
import hu.u_szeged.inf.fog.simulator.prediction.PredictionConfigurator;
import hu.u_szeged.inf.fog.simulator.provider.Instance;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Characterization of the actual Pliant decision method, without transfers. */
public class PliantApplicationStrategyTest {
    private static final class Recorder extends PliantApplicationStrategy {
        Application chosen;
        int calls;
        Recorder() { super(0.9, 2.0); }
        @Override protected void startDataTranfer(Application target, long amount) {
            chosen = target;
            calls++;
        }
    }

    private List<String> choices(int latencyA, int latencyB) {
        assertFalse(PredictionConfigurator.PREDICTION_ENABLED,
                "Run in a fresh JVM with prediction disabled for this characterization");
        Recorder r = new Recorder();
        String instanceName = "pliant-characterization-instance";
        Instance previous = Instance.allInstances.get(instanceName);
        try (RuntimeAwareTestFixture f = new RuntimeAwareTestFixture(
                r, 40, 20, latencyA, latencyB, true, false)) {
            Instance instance = new Instance(instanceName, null, null, 0.00000001);
            r.application.instance = instance;
            f.appA.instance = instance;
            f.appB.instance = instance;
            r.application.receivedData = 5000;
            f.appA.receivedData = 1000;
            f.appB.receivedData = 2000;
            List<String> result = new ArrayList<>();
            Random seeds = new Random(20261215L);
            for (int i = 0; i < 256; i++) {
                SeedSyncer.centralRnd.setSeed(seeds.nextLong());
                r.chosen = null;
                r.calls = 0;
                r.findApplication(250);
                assertEquals(1, r.calls);
                assertNotNull(r.chosen);
                assertTrue(r.chosen == r.application || r.chosen == f.appA || r.chosen == f.appB);
                result.add(r.chosen.computingAppliance.name);
            }
            return result;
        } finally {
            if (previous == null) Instance.allInstances.remove(instanceName);
            else Instance.allInstances.put(instanceName, previous);
        }
    }

    @Test void latencySwapDoesNotChangePairedChoices() {
        assertEquals(choices(5, 500), choices(500, 5));
    }

    @Test void latencyMagnitudeDoesNotChangePairedChoices() {
        assertEquals(choices(5, 20), choices(500, 2000));
    }

    @Test void sourceCanBePassedToTransferMethod() {
        List<String> selected = choices(5, 500);
        assertTrue(selected.contains("S"), "No self-target was observed in the sampled seeds");
        System.out.println("PLIANT_SELF_TARGETS=" + selected.stream().filter("S"::equals).count());
    }
}
