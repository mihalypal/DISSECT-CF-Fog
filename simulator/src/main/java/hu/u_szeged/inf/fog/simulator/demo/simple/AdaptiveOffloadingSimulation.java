
package hu.u_szeged.inf.fog.simulator.demo.simple;

import hu.mta.sztaki.lpds.cloud.simulator.Timed;
import hu.mta.sztaki.lpds.cloud.simulator.energy.powermodelling.PowerState;
import hu.mta.sztaki.lpds.cloud.simulator.iaas.PhysicalMachine;
import hu.mta.sztaki.lpds.cloud.simulator.iaas.constraints.AlterableResourceConstraints;
import hu.mta.sztaki.lpds.cloud.simulator.io.Repository;
import hu.mta.sztaki.lpds.cloud.simulator.io.VirtualAppliance;
import hu.mta.sztaki.lpds.cloud.simulator.util.PowerTransitionGenerator;
import hu.mta.sztaki.lpds.cloud.simulator.util.SeedSyncer;

import hu.u_szeged.inf.fog.simulator.application.Application;
import hu.u_szeged.inf.fog.simulator.application.strategy.*;
import hu.u_szeged.inf.fog.simulator.demo.ScenarioBase;
import hu.u_szeged.inf.fog.simulator.iot.Device;
import hu.u_szeged.inf.fog.simulator.iot.SmartDevice;
import hu.u_szeged.inf.fog.simulator.iot.mobility.GeoLocation;
import hu.u_szeged.inf.fog.simulator.iot.mobility.StaticMobilityStrategy;
import hu.u_szeged.inf.fog.simulator.iot.strategy.RandomDeviceStrategy;
import hu.u_szeged.inf.fog.simulator.node.ComputingAppliance;
import hu.u_szeged.inf.fog.simulator.provider.Instance;
import hu.u_szeged.inf.fog.simulator.util.EnergyDataCollector;
import hu.u_szeged.inf.fog.simulator.util.SimLogger;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AdaptiveOffloadingSimulation {

    private static final long DEVICE_DURATION =
            10L * 60 * 60 * 1000;

    private static final long DEVICE_FREQUENCY = 60_000L;
    private static final long DEVICE_FILE_SIZE = 100L;

    private static final long APPLICATION_FREQUENCY = 60_000L;
    private static final long TASK_SIZE = 250L;
    private static final double TASK_INSTRUCTIONS = 2_500.0;

    private static final ArrayList<AdaptiveApplicationStrategy>
            customStrategies = new ArrayList<>();

    private static ApplicationStrategy createStrategy(
            String strategy,
            double activationRatio,
            double transferDivider,
            double minimumImprovement) {

        switch (strategy.toLowerCase(Locale.ROOT)) {

            case "default":
                DefaultApplicationStrategy defaultStrategy =
                        new DefaultApplicationStrategy();

                defaultStrategy.activationRatio = activationRatio;
                defaultStrategy.transferDivider = transferDivider;

                return defaultStrategy;

            case "random":
                return new RandomApplicationStrategy(
                        activationRatio,
                        transferDivider
                );

            case "holddown":
                return new HoldDownApplicationStrategy(
                        activationRatio,
                        transferDivider
                );

            case "pushup":
                return new PushUpApplicationStrategy(
                        activationRatio,
                        transferDivider
                );

            case "runtimeaware":
            case "runtime":
                return new RuntimeAwareApplicationStrategy(
                        activationRatio,
                        transferDivider
                );

            case "runtime-corrected":
                return new RuntimeAwareCorrectedApplicationStrategy(
                        activationRatio,
                        transferDivider
                );

            case "pliant":
                return new PliantApplicationStrategy(
                        activationRatio,
                        transferDivider
                );

            case "fixed":
            case "adaptive":

                AdaptiveApplicationStrategy custom =
                        new AdaptiveApplicationStrategy(
                                activationRatio,
                                transferDivider,
                                strategy.equalsIgnoreCase("adaptive"),
                                minimumImprovement
                        );

                customStrategies.add(custom);

                return custom;

            default:
                throw new IllegalArgumentException(
                        "Unknown strategy: " + strategy
                );
        }
    }

    public static void main(String[] args) throws Exception {

        Locale.setDefault(Locale.US);

        String strategy = args.length > 0
                ? args[0] : "adaptive";

        int deviceCount = args.length > 1
                ? Integer.parseInt(args[1]) : 10;

        long seed = args.length > 2
                ? Long.parseLong(args[2]) : 42L;

        double activationRatio = args.length > 3
                ? Double.parseDouble(args[3]) : 0.9;

        double transferDivider = args.length > 4
                ? Double.parseDouble(args[4]) : 2.0;

        double minimumImprovement = args.length > 5
                ? Double.parseDouble(args[5]) : 0.03;

        if (deviceCount <= 0
                || !Double.isFinite(activationRatio)
                || activationRatio < 0
                || !Double.isFinite(transferDivider)
                || transferDivider < 1
                || !Double.isFinite(minimumImprovement)
                || minimumImprovement < 0
                || minimumImprovement > 1) {

            throw new IllegalArgumentException(
                    "Invalid simulation parameters");
        }

        SeedSyncer.centralRnd.setSeed(seed);

        SimLogger.setLogging(1, false);

        System.out.println("=== Adaptive Offloading Simulation ===");
        System.out.println("Strategy: " + strategy);
        System.out.println("Devices: " + deviceCount);
        System.out.println("Seed: " + seed);
        System.out.println("Activation ratio: " + activationRatio);
        System.out.println("Transfer divider: " + transferDivider);
        System.out.println("Minimum improvement: "
                + minimumImprovement);

        String cloudFile = ScenarioBase.resourcePath
                + "LPDS_original.xml";

        // Node locations
        GeoLocation cloudLocation = new GeoLocation(47.50, 19.00);
        GeoLocation fog1Location = new GeoLocation(47.60, 17.90);
        GeoLocation fog2Location = new GeoLocation(46.00, 18.20);
        GeoLocation fog3Location = new GeoLocation(47.45, 21.30);

        // Physical infrastructure
        ComputingAppliance cloud = new ComputingAppliance(
                cloudFile, "cloud1", cloudLocation, 0
        );

        ComputingAppliance fog1 = new ComputingAppliance(
                cloudFile, "fog1", fog1Location, 20
        );

        ComputingAppliance fog2 = new ComputingAppliance(
                cloudFile, "fog2", fog2Location, 20
        );

        ComputingAppliance fog3 = new ComputingAppliance(
                cloudFile, "fog3", fog3Location, 20
        );

        // Energy monitoring
        new EnergyDataCollector("cloud1", cloud.iaas, true);
        new EnergyDataCollector("fog1", fog1.iaas, true);
        new EnergyDataCollector("fog2", fog2.iaas, true);
        new EnergyDataCollector("fog3", fog3.iaas, true);

        // Fog-to-cloud connections
        fog1.setParent(cloud, 77);
        fog2.setParent(cloud, 80);
        fog3.setParent(cloud, 85);

        // Fog-to-fog connections
        fog1.addNeighbor(fog2, 33);
        fog1.addNeighbor(fog3, 55);
        fog2.addNeighbor(fog3, 40);

        // VM configuration
        VirtualAppliance va = new VirtualAppliance(
                "va",
                100,
                0,
                false,
                1_073_741_824L
        );

        AlterableResourceConstraints arc =
                new AlterableResourceConstraints(
                        2,
                        0.001,
                        4_294_967_296L
                );

        Instance cloudInstance = new Instance(
                "cloud-instance",
                va,
                arc,
                0.102 / 60 / 60 / 1000
        );

        Instance fogInstance = new Instance(
                "fog-instance",
                va,
                arc,
                0.0255 / 60 / 60 / 1000
        );

        // Cloud application
        Application cloudApp = new Application(
                "Cloud-App",
                APPLICATION_FREQUENCY,
                TASK_SIZE,
                TASK_INSTRUCTIONS,
                false,
                createStrategy(
                        strategy,
                        activationRatio,
                        transferDivider,
                        minimumImprovement
                ),
                cloudInstance
        );

        // Fog applications
        Application fogApp1 = new Application(
                "Fog-App-1",
                APPLICATION_FREQUENCY,
                TASK_SIZE,
                TASK_INSTRUCTIONS,
                true,
                createStrategy(
                        strategy,
                        activationRatio,
                        transferDivider,
                        minimumImprovement
                ),
                fogInstance
        );

        Application fogApp2 = new Application(
                "Fog-App-2",
                APPLICATION_FREQUENCY,
                TASK_SIZE,
                TASK_INSTRUCTIONS,
                true,
                createStrategy(
                        strategy,
                        activationRatio,
                        transferDivider,
                        minimumImprovement
                ),
                fogInstance
        );

        Application fogApp3 = new Application(
                "Fog-App-3",
                APPLICATION_FREQUENCY,
                TASK_SIZE,
                TASK_INSTRUCTIONS,
                true,
                createStrategy(
                        strategy,
                        activationRatio,
                        transferDivider,
                        minimumImprovement
                ),
                fogInstance
        );

        cloud.addApplication(cloudApp);
        fog1.addApplication(fogApp1);
        fog2.addApplication(fogApp2);
        fog3.addApplication(fogApp3);

        // Uneven device distribution
        int fog1Devices = (int) Math.round(deviceCount * 0.60);
        int fog2Devices = (int) Math.round(deviceCount * 0.25);
        int fog3Devices = deviceCount - fog1Devices - fog2Devices;

        System.out.println("Fog 1 devices: " + fog1Devices);
        System.out.println("Fog 2 devices: " + fog2Devices);
        System.out.println("Fog 3 devices: " + fog3Devices);

        ArrayList<Device> devices = new ArrayList<>();

        for (int i = 0; i < deviceCount; i++) {

            GeoLocation location;

            if (i < fog1Devices) {
                location = fog1Location;
            } else if (i < fog1Devices + fog2Devices) {
                location = fog2Location;
            } else {
                location = fog3Location;
            }

            EnumMap<PowerTransitionGenerator.PowerStateKind,
                    Map<String, PowerState>> transitions =
                    PowerTransitionGenerator.generateTransitions(
                            0.065, 1.475, 2.0, 1, 2
                    );

            Map<String, PowerState> cpuTransitions =
                    transitions.get(
                            PowerTransitionGenerator.PowerStateKind.host
                    );

            Map<String, PowerState> storageTransitions =
                    transitions.get(
                            PowerTransitionGenerator.PowerStateKind.storage
                    );

            Map<String, PowerState> networkTransitions =
                    transitions.get(
                            PowerTransitionGenerator.PowerStateKind.network
                    );

            Repository repository = new Repository(
                    4_294_967_296L,
                    "device-repo-" + i,
                    3_250,
                    3_250,
                    3_250,
                    new HashMap<>(),
                    storageTransitions,
                    networkTransitions
            );

            PhysicalMachine localMachine = new PhysicalMachine(
                    1,
                    0.001,
                    1_073_741_824L,
                    repository,
                    0,
                    0,
                    cpuTransitions
            );

            Device device = new SmartDevice(
                    0,
                    DEVICE_DURATION,
                    DEVICE_FILE_SIZE,
                    DEVICE_FREQUENCY,
                    new StaticMobilityStrategy(location),
                    new RandomDeviceStrategy(),
                    localMachine,
                    50,
                    false
            );

            devices.add(device);
        }

        // Start simulation
        long startTime = System.nanoTime();

        Timed.simulateUntilLastEvent();

        long runtimeNs = System.nanoTime() - startTime;

        // Original simulator statistics
        ScenarioBase.calculateIoTCost();
        ScenarioBase.logBatchProcessing(runtimeNs);

        // Additional precise statistics
        printResults(
                strategy,
                deviceCount,
                seed,
                activationRatio,
                transferDivider,
                minimumImprovement,
                runtimeNs
        );

        System.out.println("=== SIMULATION COMPLETED ===");
    }

    private static void printResults(
            String strategy,
            int deviceCount,
            long seed,
            double activationRatio,
            double transferDivider,
            double minimumImprovement,
            long runtimeNs) {

        long generatedBytes = 0;
        long processedBytes = 0;
        long receivedBytes = 0;
        long locallyProcessedBytes = 0;

        int vmCount = 0;
        int taskCount = 0;

        double totalCost = 0.0;
        double totalEnergyKWh = 0.0;

        for (Device device : Device.allDevices) {
            generatedBytes += device.generatedData;
            locallyProcessedBytes += device.locallyProcessedData;
        }

        for (Application app : Application.allApplications) {

            receivedBytes += app.receivedData;
            processedBytes += app.processedData;

            vmCount += app.utilisedVms.size();
            totalCost += app.getCurrentCost();

            for (var vm : app.utilisedVms) {
                taskCount += vm.taskCounter;
            }
        }

        for (ComputingAppliance node :
                ComputingAppliance.allComputingAppliances) {

            totalEnergyKWh += EnergyDataCollector
                    .getEnergyCollector(node.iaas)
                    .energyConsumption / 1000.0 / 3_600_000.0;
        }

        long decisions = 0;
        long accepted = 0;
        long rejected = 0;

        for (AdaptiveApplicationStrategy custom : customStrategies) {
            decisions += custom.getDecisionCount();
            accepted += custom.getAcceptedCount();
            rejected += custom.getRejectedCount();
        }

        double processedRatio = generatedBytes > 0
                ? 100.0 * (processedBytes + locallyProcessedBytes)
                / generatedBytes
                : 0.0;

        System.out.println("\n=== PRECISE RESULTS ===");

        System.out.println("Generated bytes: " + generatedBytes);
        System.out.println("Received bytes: " + receivedBytes);
        System.out.println("Processed bytes: " + processedBytes);
        System.out.println("Locally processed bytes: "
                + locallyProcessedBytes);
        System.out.println("Stuck bytes: " + SmartDevice.stuckData);

        System.out.println("Processing ratio (%): " + processedRatio);

        System.out.println("Offloaded bytes: "
                + Application.totalBytesOnNetwork);

        System.out.println("Network time (ms): "
                + Application.totalTimeOnNetwork);

        System.out.println("Simulation time (ms): "
                + Timed.getFireCount());

        System.out.println("Last application action (ms): "
                + Application.lastAction);

        System.out.println("Runtime (ms): " + runtimeNs / 1_000_000.0);

        System.out.println("VM count: " + vmCount);
        System.out.println("Task count: " + taskCount);
        System.out.println("Total cost: " + totalCost);
        System.out.println("Node energy (kWh): " + totalEnergyKWh);

        if (!customStrategies.isEmpty()) {
            System.out.println("Offloading decisions: " + decisions);
            System.out.println("Accepted decisions: " + accepted);
            System.out.println("Rejected decisions: " + rejected);
        }

        System.out.println("\n=== NODE RESULTS ===");

        for (Application app : Application.allApplications) {

            System.out.println(
                    app.computingAppliance.name
                            + ": processed=" + app.processedData
                            + ", vms=" + app.utilisedVms.size()
                            + ", cost=" + app.getCurrentCost()
            );
        }

        // Machine-readable output for later experiments
        System.out.println(
                "CSV_HEADER,strategy,devices,seed,"
                        + "activation_ratio,transfer_divider,"
                        + "min_improvement,generated_bytes,"
                        + "processed_bytes,local_bytes,stuck_bytes,"
                        + "processing_ratio,offloaded_bytes,"
                        + "network_time_ms,simulation_time_ms,"
                        + "last_application_action_ms,runtime_ms,"
                        + "vm_count,task_count,cost,energy_kwh,"
                        + "decisions,accepted,rejected"
        );

        String decisionValue = customStrategies.isEmpty()
                ? "" : Long.toString(decisions);

        String acceptedValue = customStrategies.isEmpty()
                ? "" : Long.toString(accepted);

        String rejectedValue = customStrategies.isEmpty()
                ? "" : Long.toString(rejected);

        System.out.printf(
                Locale.US,
                "CSV_RESULT,%s,%d,%d,%.4f,%.4f,%.4f,"
                        + "%d,%d,%d,%d,%.6f,%d,%d,%d,%d,"
                        + "%.6f,%d,%d,%.8f,%.8f,%s,%s,%s%n",
                strategy,
                deviceCount,
                seed,
                activationRatio,
                transferDivider,
                minimumImprovement,
                generatedBytes,
                processedBytes,
                locallyProcessedBytes,
                SmartDevice.stuckData,
                processedRatio,
                Application.totalBytesOnNetwork,
                Application.totalTimeOnNetwork,
                Timed.getFireCount(),
                Application.lastAction,
                runtimeNs / 1_000_000.0,
                vmCount,
                taskCount,
                totalCost,
                totalEnergyKWh,
                decisionValue,
                acceptedValue,
                rejectedValue
        );
    }
}
