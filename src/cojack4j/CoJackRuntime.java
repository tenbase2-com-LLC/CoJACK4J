package cojack4j;

import aos.jack.jak.agent.Agent;
import aos.cojack.configuration.AgentConfiguration;
import aos.cojack.configuration.Configuration;
import aos.cojack.configuration.ValueCalculator;

/**
 * The single point of contact with the AOS CoJACK runtime. Everything that touches
 * {@code aos.cojack.*} / {@code aos.jack.*} lives here so the rest of the library stays
 * framework‑neutral and unit‑testable.
 *
 * <p>Implemented against the verified CoJACK 1.1.3 javadoc
 * ({@code AgentConfiguration.getValueCalculator} is {@code public static}, delegating to
 * {@code Configuration.getValueCalculator(agent.getBasename(), key[, attribute])}). Compile and
 * run against {@code cojack.jar} to exercise.
 */
final class CoJackRuntime {

    private CoJackRuntime() {}

    /**
     * Resolve the runtime handle for a parameter on an agent.
     *
     * @param attribute optional class simple name, or {@code null}
     */
    static Handle resolve(Agent agent, Cog param, String attribute) {
        String label = param.key() + (attribute == null ? "" : "[" + attribute + "]");
        ValueCalculator vc;
        try {
            vc = (attribute == null)
                ? AgentConfiguration.getValueCalculator(agent, param.key())
                : AgentConfiguration.getValueCalculator(agent, param.key(), attribute);
        } catch (NoSuchMethodException e) {
            // CoJACK throws this when no such parameter/attribute is configured for the agent.
            throw new IllegalArgumentException("Unknown cognitive parameter " + label, e);
        }
        if (vc == null) {
            throw new IllegalStateException(
                "No ValueCalculator for " + label
                + " — is CoJACK initialised and the agent cognitive?");
        }
        return new Handle(vc);
    }

    /**
     * Resolve a parameter handle by agent <em>basename</em> (and optional Java class name) instead of
     * a live {@link Agent}. Goes straight to the {@code Configuration} singleton — the same engine the
     * {@link #resolve(Agent, Cog, String)} path delegates to — so it works in a plain Java app with
     * no JACK kernel. Requires {@link #initConfig(String)} to have loaded the cognitive config.
     */
    static Handle resolveByName(String agentBasename, String agentClass, Cog param, String attribute) {
        String cls = (agentClass == null) ? Configuration.NO_AGENT_CLASS : agentClass;
        String label = param.key() + (attribute == null ? "" : "[" + attribute + "]");
        ValueCalculator vc;
        try {
            vc = (attribute == null)
                ? Configuration.getValueCalculator(agentBasename, cls, param.key())
                : Configuration.getValueCalculator(agentBasename, cls, param.key(), attribute);
        } catch (NoSuchMethodException e) {
            throw new IllegalArgumentException("Unknown cognitive parameter " + label, e);
        }
        if (vc == null) {
            throw new IllegalStateException("No ValueCalculator for " + label + " — is CoJACK config loaded?");
        }
        return new Handle(vc);
    }

    /**
     * Load the CoJACK cognitive configuration from a main properties file (e.g. {@code data/cojack.xml},
     * which classpath‑resolves the cognitive XML it points at). Idempotent enough for app startup.
     */
    static void initConfig(String propertiesFile) {
        try {
            Configuration.init(propertiesFile);
        } catch (Exception e) {
            throw new IllegalStateException("CoJACK config init failed for " + propertiesFile, e);
        }
    }

    // ── Moderator reservoirs (User Guide §7.7, §8.8.4) ───────────────────────────
    // The reservoir's decay *formula* is defined in the cognitive config; these drive its level
    // and read the moderated value. All delegate to public static Configuration methods.

    static boolean isReservoir(String agentBasename, String moderator) {
        return Configuration.isReservoirModerator(agentBasename, moderator);
    }

    /** Set the reservoir level for one agent at a tick. */
    static void reservoirUpdate(String agentBasename, String moderator, double level, long tick) {
        Configuration.moderatorReservoirUpdate(agentBasename, moderator, level, tick);
    }

    /** Set the reservoir level for every agent that has this moderator. */
    static void reservoirUpdateAll(String moderator, double level, long tick) {
        Configuration.moderatorReservoirUpdate(moderator, level, tick);
    }

    /** Reservoir level computed by the decay formula at {@code tick}. */
    static double reservoirCurrent(String agentBasename, String moderator, long tick) {
        return Configuration.moderatorCurrentReservoir(agentBasename, moderator, tick);
    }

    /** Last reservoir level recorded, without re‑running the formula. */
    static double reservoirLast(String agentBasename, String moderator) {
        return Configuration.moderatorLastReservoir(agentBasename, moderator);
    }

    /**
     * Wraps a {@link ValueCalculator} and routes writes through the chosen {@link ApplyMode}.
     * {@code BASE} → {@code setBase(...)}; {@code OVERRIDE} → {@code setValueAt(...)} (locks).
     */
    static final class Handle {
        private final ValueCalculator vc;

        Handle(ValueCalculator vc) { this.vc = vc; }

        void set(ApplyMode mode, double value, long tick) {
            if (mode == ApplyMode.OVERRIDE) vc.setValueAt(value, tick);
            else                            vc.setBase(value, tick);
        }

        void set(ApplyMode mode, boolean value, long tick) {
            if (mode == ApplyMode.OVERRIDE) vc.setValueAt(value, tick);
            else                            vc.setBase(value, tick);
        }

        void set(ApplyMode mode, String value, long tick) {
            if (mode == ApplyMode.OVERRIDE) vc.setValueAt(value, tick);
            else                            vc.setBase(value, tick);
        }

        double getDoubleAt(long tick)  { return vc.getValueDoubleAt(tick); }
        String getStringAt(long tick)  { return vc.getValueStringAt(tick); }
        boolean getBoolAt(long tick)   { return vc.getValueBooleanAt(tick); }

        /** Release an OVERRIDE lock so moderation resumes. */
        void unlock(long tick) { vc.setLocked(false, tick); }
    }
}
