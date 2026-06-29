package cojack4j;

/**
 * Static factories for cognitive‑parameter settings, designed for {@code import static}.
 *
 * <p>Provides the friendly Bing‑style aliases ({@link #Decay}, {@link #Noise}, …) plus a generic
 * {@link #param} entry point so that <em>every</em> parameter in {@link Cog} is reachable.
 *
 * <pre>{@code
 *   import static cojack4j.CognitiveParameters.*;
 *   import static java.util.stream.Stream.of;
 *
 *   of( DefaultAction(2.0), Activation(0.85), Decay(0.12),
 *       Threshold(0.6), Latency(150), Noise(0.05) )
 *     .collect(CoJack4J.into(agent));
 * }</pre>
 *
 * <p>Method names intentionally violate Java naming convention (capitalised) to read as a DSL and
 * to match the user's reference sketch.
 */
public final class CognitiveParameters {

    private CognitiveParameters() {}

    // ── Friendly aliases (see design doc §3.1) ───────────────────────────────────

    /** {@code DEFAULT_ACTION_TIME} — cognitive action/belief‑modification delay. */
    public static CognitiveSetting DefaultAction(double seconds) { return Cog.DEFAULT_ACTION_TIME.set(seconds); }

    /** {@code BASE_LEVEL_ACTIVATION} — base activation level. */
    public static CognitiveSetting Activation(double level) { return Cog.BASE_LEVEL_ACTIVATION.set(level); }

    /** {@code DECAY_RATE} — memory decay rate. */
    public static CognitiveSetting Decay(double rate) { return Cog.DECAY_RATE.set(rate); }

    /** {@code ACTIVATION_THRESHOLD} — retrieval threshold ("tau"). */
    public static CognitiveSetting Threshold(double tau) { return Cog.ACTIVATION_THRESHOLD.set(tau); }

    /** {@code LATENCY_FACTOR} — retrieval latency factor. */
    public static CognitiveSetting Latency(double factor) { return Cog.LATENCY_FACTOR.set(factor); }

    /** {@code ACTIVATION_NOISE} — activation noise. */
    public static CognitiveSetting Noise(double noise) { return Cog.ACTIVATION_NOISE.set(noise); }

    // ── Generic entry points (cover ALL parameters) ──────────────────────────────

    public static CognitiveSetting param(Cog p, double value)  { return p.set(value); }
    public static CognitiveSetting param(Cog p, String value)  { return p.set(value); }
    public static CognitiveSetting param(Cog p, boolean value) { return p.set(value); }
    public static CognitiveSetting seed(Cog p, long value)     { return p.seed(value); }

    /** Per‑type override: {@code param(PLAN_VALUE, "EngagePlan", 5.0)}. */
    public static CognitiveSetting param(Cog p, String attribute, double value) { return p.of(attribute).set(value); }
}
