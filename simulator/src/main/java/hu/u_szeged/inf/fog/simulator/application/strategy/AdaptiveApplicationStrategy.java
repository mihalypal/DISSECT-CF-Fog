
package hu.u_szeged.inf.fog.simulator.application.strategy;

import hu.u_szeged.inf.fog.simulator.application.Application;
import hu.u_szeged.inf.fog.simulator.node.ComputingAppliance;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class AdaptiveApplicationStrategy extends ApplicationStrategy {

    private static final double LATENCY_REFERENCE = 100.0;
    private static final double BACKLOG_REFERENCE = 10.0;
    private static final double TRANSFER_REFERENCE = 5.0;

    private final boolean adaptive;
    private final double minimumImprovement;

    private long decisionCount;
    private long acceptedCount;
    private long rejectedCount;
    private long requestedTransferBytes;

    public AdaptiveApplicationStrategy(
            double activationRatio,
            double transferDivider,
            boolean adaptive,
            double minimumImprovement) {

        if (!Double.isFinite(activationRatio)
                || activationRatio < 0
                || !Double.isFinite(transferDivider)
                || transferDivider < 1
                || !Double.isFinite(minimumImprovement)
                || minimumImprovement < 0
                || minimumImprovement > 1) {

            throw new IllegalArgumentException(
                    "Invalid offloading configuration");
        }

        this.activationRatio = activationRatio;
        this.transferDivider = transferDivider;
        this.adaptive = adaptive;
        this.minimumImprovement = minimumImprovement;
    }

    @Override
    public void findApplication(long dataForTransfer) {

        decisionCount++;

        if (dataForTransfer <= 0) {
            rejectedCount++;
            return;
        }

        long localBacklog = Math.max(
                0L,
                application.receivedData - application.processedData
        );

        if (dataForTransfer > localBacklog) {
            rejectedCount++;
            return;
        }

        ComputingAppliance source = application.computingAppliance;

        double[] weights = selectWeights(
                source.getLoadOfResource(),
                (double) localBacklog / application.tasksize
        );

        double localScore = calculateScore(
                application,
                0,
                0,
                weights
        );

        Application bestApplication = null;
        double bestScore = Double.POSITIVE_INFINITY;

        Set<ComputingAppliance> candidates =
                new LinkedHashSet<>(getComputingAppliances());

        Map<String, Integer> latencies =
                source.iaas.repositories.get(0).getLatencies();

        for (ComputingAppliance node : candidates) {

            if (node == null
                    || node == source
                    || node.applications == null
                    || node.applications.isEmpty()
                    || node.iaas == null
                    || node.iaas.repositories.isEmpty()) {
                continue;
            }

            String repositoryName =
                    node.iaas.repositories.get(0).getName();

            Integer latency = latencies.get(repositoryName);

            if (latency == null || latency < 0) {
                continue;
            }

            for (Application candidate : node.applications) {

                if (candidate == null
                        || candidate == application
                        || candidate.tasksize <= 0) {
                    continue;
                }

                double score = calculateScore(
                        candidate,
                        latency,
                        dataForTransfer,
                        weights
                );

                if (score < bestScore) {
                    bestScore = score;
                    bestApplication = candidate;
                }
            }
        }

        if (bestApplication != null
                && localScore - bestScore > minimumImprovement) {

            acceptedCount++;
            requestedTransferBytes += dataForTransfer;

            startDataTranfer(
                    bestApplication,
                    dataForTransfer
            );

        } else {
            rejectedCount++;
        }
    }

    private double calculateScore(
            Application app,
            int latency,
            long additionalData,
            double[] weights) {

        double load = clamp(
                app.computingAppliance.getLoadOfResource() / 100.0
        );

        double networkLatency = normalize(
                latency,
                LATENCY_REFERENCE
        );

        double backlogBytes = Math.max(
                0.0,
                (double) app.receivedData - app.processedData
        ) + additionalData;

        double backlogTasks = backlogBytes / app.tasksize;

        double backlog = normalize(
                backlogTasks,
                BACKLOG_REFERENCE
        );

        double incoming = normalize(
                app.incomingData + (additionalData > 0 ? 1 : 0),
                TRANSFER_REFERENCE
        );

        return weights[0] * load
                + weights[1] * networkLatency
                + weights[2] * backlog
                + weights[3] * incoming;
    }

    private double[] selectWeights(
            double sourceLoad,
            double sourceBacklog) {

        if (!adaptive) {
            return new double[]{
                    0.30, 0.30, 0.30, 0.10
            };
        }

        // High workload
        if (sourceLoad >= 70 || sourceBacklog >= 10) {
            return new double[]{
                    0.35, 0.15, 0.35, 0.15
            };
        }

        // Medium workload
        if (sourceLoad >= 30 || sourceBacklog >= 3) {
            return new double[]{
                    0.30, 0.30, 0.30, 0.10
            };
        }

        // Low workload
        return new double[]{
                0.25, 0.50, 0.15, 0.10
        };
    }

    private static double normalize(
            double value,
            double reference) {

        value = Math.max(0.0, value);

        return value / (value + reference);
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    public long getDecisionCount() {
        return decisionCount;
    }

    public long getAcceptedCount() {
        return acceptedCount;
    }

    public long getRejectedCount() {
        return rejectedCount;
    }

    public long getRequestedTransferBytes() {
        return requestedTransferBytes;
    }
}
