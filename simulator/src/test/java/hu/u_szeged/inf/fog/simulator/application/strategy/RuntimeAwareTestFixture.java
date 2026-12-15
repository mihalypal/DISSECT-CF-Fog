package hu.u_szeged.inf.fog.simulator.application.strategy;

import hu.u_szeged.inf.fog.simulator.application.Application;
import hu.u_szeged.inf.fog.simulator.demo.ScenarioBase;
import hu.u_szeged.inf.fog.simulator.iot.mobility.GeoLocation;
import hu.u_szeged.inf.fog.simulator.node.ComputingAppliance;
import java.util.ArrayList;
import java.util.List;

/** Uses real repositories, deterministic synthetic CPU load and no actual transfer. */
final class RuntimeAwareTestFixture implements AutoCloseable {
    private final List<ComputingAppliance> nodes = new ArrayList<>();
    private final List<Application> apps = new ArrayList<>();
    final ComputingAppliance source, a, b;
    final Application appA, appB;

    private static final class FixedLoadNode extends ComputingAppliance {
        private final double load;
        FixedLoadNode(String name, double load) {
            super(ScenarioBase.resourcePath + "LPDS_original.xml", name,
                    new GeoLocation(47.0, 19.0), 50);
            this.load = load;
        }
        @Override public double getLoadOfResource() { return load; }
    }
    private ComputingAppliance node(String name, double load) {
        ComputingAppliance n = new FixedLoadNode(name, load);
        nodes.add(n);
        n.iaas.repositories.get(0).addLatencies(n.iaas.repositories.get(0).getName(), 0);
        return n;
    }
    private Application app(ComputingAppliance node, ApplicationStrategy strategy) {
        // Instance is not used: no VM deployment, scheduling or real transfers.
        Application a = new Application(node.name + "-app", 60000, 250, 2500,
                true, strategy, null);
        apps.add(a);
        a.computingAppliance = node;
        node.applications.add(a);
        return a;
    }
    RuntimeAwareTestFixture(ApplicationStrategy strategy, double loadA, double loadB,
                            int latencyA, int latencyB, boolean interlink, boolean reverse) {
        source = node("S", 80);
        a = node("A", loadA);
        b = node("B", loadB);
        if (reverse) { source.addNeighbor(b, latencyB); source.addNeighbor(a, latencyA); }
        else { source.addNeighbor(a, latencyA); source.addNeighbor(b, latencyB); }
        if (interlink) a.addNeighbor(b, 50);
        app(source, strategy);
        appA = app(a, new DefaultApplicationStrategy());
        appB = app(b, new DefaultApplicationStrategy());
    }
    @Override public void close() {
        Application.allApplications.removeAll(apps);
        ComputingAppliance.allComputingAppliances.removeAll(nodes);
    }
}
