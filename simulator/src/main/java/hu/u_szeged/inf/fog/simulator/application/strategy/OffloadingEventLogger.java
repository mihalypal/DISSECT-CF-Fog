package hu.u_szeged.inf.fog.simulator.application.strategy;

import hu.mta.sztaki.lpds.cloud.simulator.Timed;
import hu.u_szeged.inf.fog.simulator.application.Application;
import java.util.concurrent.atomic.AtomicLong;

/** Optional diagnostic trace; no simulation state is modified. */
public final class OffloadingEventLogger {
    private static final boolean ENABLED = Boolean.getBoolean("offloading.trace");
    private static final AtomicLong IDS = new AtomicLong();
    private OffloadingEventLogger() { }
    public static long begin(ApplicationStrategy strategy, Application target, long bytes) {
        if (!ENABLED) return 0;
        long id = IDS.incrementAndGet();
        emit(id, "START", strategy, target, bytes);
        return id;
    }
    public static void emit(long id, String event, ApplicationStrategy strategy, Application target, long bytes) {
        if (id == 0) return;
        Application source = strategy.application;
        System.out.println("OFFLOAD_EVENT," + id + "," + Timed.getFireCount() + "," + event + ","
                + strategy.getClass().getSimpleName() + "," + csv(source.computingAppliance.name) + ","
                + csv(target.computingAppliance.name) + "," + csv(source.name) + "," + csv(target.name) + ","
                + bytes + "," + source.computingAppliance.getLoadOfResource() + ","
                + target.computingAppliance.getLoadOfResource() + ","
                + (source.receivedData - source.processedData) + ","
                + (target.receivedData - target.processedData) + "," + (source == target));
    }
    private static String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
