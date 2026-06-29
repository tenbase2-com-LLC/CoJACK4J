package cojack4j;

import aos.cojack.configuration.JvmConfiguration;
import aos.cojack.util.CjDataLogger;
import aos.cojack.util.CjTracer;
import aos.cojack.util.activationMonitor.gui.ActivationMonitor;
import aos.cojack.util.probing.gui.ProbeDialog;

/**
 * Launches the CoJACK runtime GUIs. The only place that touches the AOS GUI classes.
 *
 * <p>For the trace and datalog windows, visibility is gated by config flags that
 * {@code CjTracer/CjDataLogger.initialize()} read from {@link JvmConfiguration}; this forces them on
 * (after {@code CoJack4J.init(...)} has loaded the config) without editing any data file.
 */
final class CoJackGui {

    private CoJackGui() {}

    static void show(Gui gui) {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("Cannot show " + gui + " GUI: no display (headless JVM)");
        }
        switch (gui) {
            case TRACE -> {
                JvmConfiguration.setProperty("aos.cojack.tracer.traceOnGUI", true);
                CjTracer.initialize();
            }
            case DATALOG -> {
                JvmConfiguration.setProperty("aos.cojack.datalog.traceOnGUI", true);
                try {
                    CjDataLogger.initialize();
                } catch (Exception e) {
                    throw new IllegalStateException("Datalog GUI init failed", e);
                }
            }
            case PROBE -> ProbeDialog.show();
            case ACTIVATION -> ActivationMonitor.show();
        }
    }
}
