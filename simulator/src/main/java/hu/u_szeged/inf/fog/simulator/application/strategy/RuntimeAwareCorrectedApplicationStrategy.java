package hu.u_szeged.inf.fog.simulator.application.strategy;

import hu.mta.sztaki.lpds.cloud.simulator.util.SeedSyncer;
import hu.u_szeged.inf.fog.simulator.application.Application;
import hu.u_szeged.inf.fog.simulator.node.ComputingAppliance;
import java.util.Map;

/** RuntimeAware baseline with source-relative latency lookup.
 * Retains strict conjunction and candidate order; not a new optimization policy.
 */
public class RuntimeAwareCorrectedApplicationStrategy extends ApplicationStrategy {
    public RuntimeAwareCorrectedApplicationStrategy(double activationRatio, double transferDivider) {
        this.activationRatio = activationRatio;
        this.transferDivider = transferDivider;
    }

    @Override
    public void findApplication(long dataForTransfer) {
        Map<String, Integer> latencies = application.computingAppliance.iaas
                .repositories.get(0).getLatencies();
        ComputingAppliance selected = null;
        int selectedLatency = 0;
        for (ComputingAppliance candidate : getComputingAppliances()) {
            // Explicit policy for incomplete topology: skip unreachable candidates.
            Integer latency = latencies.get(candidate.iaas.repositories.get(0).getName());
            if (latency == null || latency < 0 || candidate.applications == null
                    || candidate.applications.isEmpty()) {
                continue;
            }
            if (selected == null || (selected.getLoadOfResource() > candidate.getLoadOfResource()
                    && selectedLatency > latency)) {
                selected = candidate;
                selectedLatency = latency;
            }
        }
        if (selected != null) {
            Application chosen = selected.applications.get(
                    SeedSyncer.centralRnd.nextInt(selected.applications.size()));
            startDataTranfer(chosen, dataForTransfer);
        }
    }
}
