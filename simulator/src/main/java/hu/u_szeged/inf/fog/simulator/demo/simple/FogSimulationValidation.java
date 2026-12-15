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
import hu.u_szeged.inf.fog.simulator.application.strategy.RuntimeAwareApplicationStrategy;
import hu.u_szeged.inf.fog.simulator.demo.ScenarioBase;
import hu.u_szeged.inf.fog.simulator.iot.Device;
import hu.u_szeged.inf.fog.simulator.iot.EdgeDevice;
import hu.u_szeged.inf.fog.simulator.iot.SmartDevice;
import hu.u_szeged.inf.fog.simulator.iot.mobility.GeoLocation;
import hu.u_szeged.inf.fog.simulator.iot.mobility.StaticMobilityStrategy;
import hu.u_szeged.inf.fog.simulator.iot.mobility.RandomWalkMobilityStrategy;
import hu.u_szeged.inf.fog.simulator.iot.strategy.RandomDeviceStrategy;
import hu.u_szeged.inf.fog.simulator.node.ComputingAppliance;
import hu.u_szeged.inf.fog.simulator.provider.Instance;
import hu.u_szeged.inf.fog.simulator.util.EnergyDataCollector;
import hu.u_szeged.inf.fog.simulator.util.SimLogger;
import java.util.*;

public class FogSimulationValidation {

    public static void main(String[] args) throws Exception {
        // Usage: <seed> <mobile|static> <original|wide>
        if (args.length != 3 || !(args[1].equals("mobile") || args[1].equals("static"))
                || !(args[2].equals("original") || args[2].equals("wide"))) {
            throw new IllegalArgumentException("Usage: <seed> <mobile|static> <original|wide>");
        }
        long seed = Long.parseLong(args[0]);
        boolean mobile = args[1].equals("mobile");
        boolean wide = args[2].equals("wide");
        Locale.setDefault(Locale.US);
        SeedSyncer.centralRnd.setSeed(seed);
        // Independent position stream keeps starting coordinates paired across conditions.
        Random positionRandom = new Random(seed);
        SimLogger.setLogging(1, true);
        System.out.printf("Validation: seed=%d mobility=%s coverage=%s%n", seed, args[1], args[2]);

        String cloudfile = ScenarioBase.resourcePath + "LPDS_original.xml";

        VirtualAppliance va = new VirtualAppliance("va", 100, 0, false, 1_073_741_824L);
        AlterableResourceConstraints arc = new AlterableResourceConstraints(2, 0.001, 4_294_967_296L);

        ComputingAppliance cloud1 = new ComputingAppliance(cloudfile, "cloud1", new GeoLocation(47.45, 21.3), 100);
        ComputingAppliance fog1 = new ComputingAppliance(cloudfile, "fog1", new GeoLocation(47.6, 17.9), wide ? 500 : 50);
        ComputingAppliance fog2 = new ComputingAppliance(cloudfile, "fog2", new GeoLocation(46.0, 18.2), wide ? 500 : 50);

        new EnergyDataCollector("cloud1", cloud1.iaas, true);
        new EnergyDataCollector("fog1", fog1.iaas, true);
        new EnergyDataCollector("fog2", fog2.iaas, true);
        
        fog1.setParent(cloud1, 77);
        fog2.setParent(cloud1, 80);
        
        fog1.addNeighbor(fog2, 33);

        Instance instance1 = new Instance("instance1", va, arc, 0.0255 / 60 / 60 / 1000);
        Instance instance2 = new Instance("instance2", va, arc, 0.051 / 60 / 60 / 1000);
        Instance instance3 = new Instance("instance3", va, arc, 0.102 / 60 / 60 / 1000);

        Application application1 = new Application("App-1", 1 * 60 * 1000, 250, 2_500, false,
                new RuntimeAwareApplicationStrategy(0.9, 2.0), instance3);
        Application application2 = new Application("App-2", 1 * 60 * 1000, 250, 2_500, true,
                new RuntimeAwareApplicationStrategy(0.9, 2.0), instance2);
        Application application3 = new Application("App-3", 1 * 60 * 1000, 250, 2_500, true,
                new RuntimeAwareApplicationStrategy(0.9, 2.0), instance1);

        cloud1.addApplication(application1);
        fog1.addApplication(application2);
        fog2.addApplication(application3);

        ArrayList<Device> deviceList = new ArrayList<Device>();
        for (int i = 0; i < 10; i++) {
            HashMap<String, Integer> latencyMap = new HashMap<String, Integer>();
            EnumMap<PowerTransitionGenerator.PowerStateKind, Map<String, PowerState>> transitions = 
                    PowerTransitionGenerator.generateTransitions(0.065, 1.475, 2.0, 1, 2);

            final Map<String, PowerState> cpuTransitions = transitions.get(PowerTransitionGenerator.PowerStateKind.host);
            final Map<String, PowerState> stTransitions = transitions.get(PowerTransitionGenerator.PowerStateKind.storage);
            final Map<String, PowerState> nwTransitions = transitions.get(PowerTransitionGenerator.PowerStateKind.network);

            Repository repo = new Repository(4_294_967_296L, "mc-repo" + i, 3250, 3250, 3250, latencyMap, stTransitions, nwTransitions); // 26 Mbit/s
            PhysicalMachine localMachine = new PhysicalMachine(2, 0.001, 2_147_483_648L, repo, 0, 0, cpuTransitions);

            Device device;
            double step = positionRandom.nextDouble();
            GeoLocation location = new GeoLocation(i % 2 == 0 ? 47 + step : 47 - step, 19 - step); 
            if (i % 2 == 0) {
                device = new EdgeDevice(0, 10 * 60 * 60 * 1000, 100, 60 * 1000, 
                        (mobile ? new RandomWalkMobilityStrategy(location, 0.0027, 0.0055, 10_000)
                                : new StaticMobilityStrategy(location)),
                        new RandomDeviceStrategy(), localMachine, 0.1, 50, true);
            } else {
                device  = new SmartDevice(0, 10 * 60 * 60 * 1000, 100, 60 * 1000, 
                        (mobile ? new RandomWalkMobilityStrategy(location, 0.0027, 0.0055, 10_000)
                                : new StaticMobilityStrategy(location)),
                        new RandomDeviceStrategy(), localMachine, 50, true);
            }
            deviceList.add(device);
        }

        long starttime = System.nanoTime();
        Timed.simulateUntilLastEvent();
        long stoptime = System.nanoTime();

        ScenarioBase.calculateIoTCost();
        ScenarioBase.logBatchProcessing(stoptime - starttime);
        // No visualisation: avoid external Python dependencies during batch runs.
        long generated = 0, local = 0, received = 0, processed = 0;
        for (Device device : Device.allDevices) {
            generated += device.generatedData;
            local += device.locallyProcessedData;
        }
        for (Application app : Application.allApplications) {
            received += app.receivedData;
            processed += app.processedData;
        }
        long stuck = SmartDevice.stuckData;
        long balance = generated - processed - local - stuck;
        double stuckPercent = generated == 0 ? 0 : 100.0 * stuck / generated;
        System.out.println("CSV_HEADER,seed,mobility,coverage,generated_bytes,received_bytes,processed_bytes,local_bytes,stuck_bytes,stuck_percent,balance_bytes,app_last_action_ms,device_last_action_ms,action_difference_ms,simulation_ms,runtime_ms,offloaded_bytes,network_time_ms");
        System.out.printf(Locale.US,
                "CSV_RESULT,%d,%s,%s,%d,%d,%d,%d,%d,%.8f,%d,%d,%d,%d,%d,%.6f,%d,%d%n",
                seed, args[1], args[2], generated, received, processed, local, stuck,
                stuckPercent, balance, Application.lastAction, Device.lastAction,
                Application.lastAction - Device.lastAction, Timed.getFireCount(),
                (stoptime - starttime) / 1_000_000.0,
                Application.totalBytesOnNetwork, Application.totalTimeOnNetwork);
        System.out.println("=== VALIDATION COMPLETED ===");
    }
}
