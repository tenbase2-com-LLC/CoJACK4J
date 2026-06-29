package cojack4j;

import aos.jack.jak.agent.Agent;

import java.util.function.LongSupplier;
import java.util.stream.Collector;
import java.util.stream.DoubleStream;
import java.util.stream.LongStream;

/**
 * Entry point for the {@code java.util.stream}‑native integration: {@link Collector}s that apply a
 * {@code Stream<CognitiveSetting>} to a CoJACK agent, and helpers to read parameter values back out
 * as a {@link DoubleStream}.
 *
 * <pre>{@code
 *   import static cojack4j.CognitiveParameters.*;
 *   import static java.util.stream.Stream.of;
 *
 *   of(DefaultAction(2.0), Decay(0.12), Noise(0.05)).collect(CoJack4J.into(agent));
 * }</pre>
 */
public final class CoJack4J {

    private CoJack4J() {}

    // ── Headless bootstrap (plain Java app, no JACK kernel / CatMan) ──────────────

    /**
     * Load the CoJACK cognitive configuration so the by‑name paths
     * ({@link #into(String)}, {@link #sample(String, Cog, LongStream)},
     * {@link CognitiveProfile#applyTo(String)}) resolve. Point it at the main properties file
     * (e.g. {@code "data/cojack.xml"}); the project root must be on the classpath so the cognitive
     * XML it references resolves as a resource.
     */
    public static void init(String propertiesFile) { CoJackRuntime.initConfig(propertiesFile); }

    // ── Runtime GUIs (User Guide §10) ────────────────────────────────────────────

    /**
     * Open a CoJACK runtime GUI (trace, datalog, probing, activation monitor). Needs a display and a
     * prior {@link #init(String)}. Designed as a "stream option":
     * <pre>{@code Stream.of(Gui.TRACE, Gui.DATALOG, Gui.PROBE).forEach(CoJack4J::show);}</pre>
     */
    public static void show(Gui gui) { CoJackGui.show(gui); }

    /** Open several GUIs at once. */
    public static void show(Gui... guis) { for (Gui g : guis) CoJackGui.show(g); }

    // ── Terminal collectors: apply settings to an agent ──────────────────────────

    /** Apply each streamed setting to {@code agent} as a configuration baseline, return the agent. */
    public static Collector<CognitiveSetting, ?, Agent> into(Agent agent) {
        return into(agent, ApplyMode.BASE, 0L);
    }

    /** Apply each streamed setting as a locked runtime override at {@code tick}, return the agent. */
    public static Collector<CognitiveSetting, ?, Agent> override(Agent agent, long tick) {
        return into(agent, ApplyMode.OVERRIDE, tick);
    }

    /**
     * Override using a clock that supplies the current agent tick at collect time — for callers
     * driving CoJACK from a sim clock (e.g. {@code CoJack4J.override(agent, simClock::now)}).
     */
    public static Collector<CognitiveSetting, ?, Agent> override(Agent agent, LongSupplier clock) {
        return into(agent, ApplyMode.OVERRIDE, clock.getAsLong());
    }

    /**
     * Full control: apply each streamed setting to {@code agent} with {@code mode} at {@code tick}.
     *
     * <p>Implemented as collect‑then‑apply: settings are gathered into a {@link CognitiveProfile}
     * and applied once in the finisher, so a single (sequential or parallel) collect produces one
     * well‑defined application pass. Returns {@code agent} for fluent chaining.
     */
    public static Collector<CognitiveSetting, ?, Agent> into(Agent agent, ApplyMode mode, long tick) {
        return Collector.of(
            () -> new CognitiveProfile.Builder(mode),
            CognitiveProfile.Builder::add,
            CognitiveProfile.Builder::merge,
            builder -> {
                builder.build().at(tick).accept(agent);
                return agent;
            }
        );
    }

    // ── Terminal collectors: apply settings by agent basename (no Agent object) ──

    /** Apply each streamed setting to the named agent as a configuration baseline; returns the basename. */
    public static Collector<CognitiveSetting, ?, String> into(String agentBasename) {
        return into(agentBasename, null);
    }

    /** Apply each streamed setting to the named agent (and class) as a baseline; returns the basename. */
    public static Collector<CognitiveSetting, ?, String> into(String agentBasename, String agentClass) {
        return Collector.of(
            () -> new CognitiveProfile.Builder(ApplyMode.BASE),
            CognitiveProfile.Builder::add,
            CognitiveProfile.Builder::merge,
            builder -> { builder.build().applyTo(agentBasename, agentClass); return agentBasename; }
        );
    }

    // ── Collect into a reusable profile (no agent touched) ───────────────────────

    public static Collector<CognitiveSetting, ?, CognitiveProfile> toProfile() {
        return toProfile(ApplyMode.BASE);
    }

    public static Collector<CognitiveSetting, ?, CognitiveProfile> toProfile(ApplyMode mode) {
        return Collector.of(
            () -> new CognitiveProfile.Builder(mode),
            CognitiveProfile.Builder::add,
            CognitiveProfile.Builder::merge,
            CognitiveProfile.Builder::build
        );
    }

    // ── Read side: sample a parameter over ticks as a DoubleStream ───────────────

    /** Value of {@code param} on {@code agent} at each tick in {@code ticks}. */
    public static DoubleStream sample(Agent agent, Cog param, LongStream ticks) {
        return sample(agent, param, null, ticks);
    }

    /** Value of {@code param}[{@code attribute}] on {@code agent} at each tick in {@code ticks}. */
    public static DoubleStream sample(Agent agent, Cog param, String attribute, LongStream ticks) {
        CoJackRuntime.Handle h = CoJackRuntime.resolve(agent, param, attribute);
        return ticks.mapToDouble(h::getDoubleAt);
    }

    /** Value of {@code param} for the named agent at each tick in {@code ticks} (by basename). */
    public static DoubleStream sample(String agentBasename, Cog param, LongStream ticks) {
        CoJackRuntime.Handle h = CoJackRuntime.resolveByName(agentBasename, null, param, null);
        return ticks.mapToDouble(h::getDoubleAt);
    }

    // ── Moderator reservoirs (User Guide §7.7, §8.8.4) ───────────────────────────
    // A reservoir is a moderator level that decays per a formula defined in the cognitive config.
    // These drive the level and read it back; the formula itself lives in the config / config GUI.

    /** True if {@code moderator} on {@code agentBasename} is reservoir‑based. */
    public static boolean isReservoirModerator(String agentBasename, String moderator) {
        return CoJackRuntime.isReservoir(agentBasename, moderator);
    }

    /** Set a moderator's reservoir level for one agent, effective at {@code tick}. */
    public static void setReservoir(String agentBasename, String moderator, double level, long tick) {
        CoJackRuntime.reservoirUpdate(agentBasename, moderator, level, tick);
    }

    /** Set a moderator's reservoir level for every agent that has it, effective at {@code tick}. */
    public static void setReservoirForAll(String moderator, double level, long tick) {
        CoJackRuntime.reservoirUpdateAll(moderator, level, tick);
    }

    /** The reservoir level computed by its decay formula at {@code tick}. */
    public static double reservoir(String agentBasename, String moderator, long tick) {
        return CoJackRuntime.reservoirCurrent(agentBasename, moderator, tick);
    }

    /**
     * Sample a reservoir's level across {@code ticks} as a {@link DoubleStream} — a stream view of the
     * decay formula over time (e.g. to plot caffeine/fatigue decay).
     */
    public static DoubleStream sampleReservoir(String agentBasename, String moderator, LongStream ticks) {
        return ticks.mapToDouble(t -> CoJackRuntime.reservoirCurrent(agentBasename, moderator, t));
    }
}
