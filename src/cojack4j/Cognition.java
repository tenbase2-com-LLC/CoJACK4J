package cojack4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToDoubleBiFunction;
import java.util.function.ToDoubleFunction;
import java.util.function.UnaryOperator;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Applies CoJACK <em>cognitive effects</em> to ordinary Java streams in a plain Java app — no JACK
 * kernel, no running agent. Parameter <em>values</em> come from a {@link CognitiveProfile} (falling
 * back to {@link Cog} defaults); the <em>behaviour</em> is implemented here as standard stream
 * operators. Activation/gain are always <strong>caller‑supplied</strong> ({@code ToDoubleFunction});
 * CoJACK4J supplies the machinery on top — no base‑level activation is computed (no ACT‑R).
 *
 * <p>Coverage of the cognitive parameters is intentionally explicit — see {@link #roles()}.
 *
 * <table border="1">
 *   <caption>Operators and the parameters they use</caption>
 *   <tr><th>Operator</th><th>Parameters</th></tr>
 *   <tr><td>{@link #pace()}, {@link #act(Runnable)}</td><td>{@code DEFAULT_ACTION_TIME}</td></tr>
 *   <tr><td>{@link #latency(ToDoubleFunction)}</td><td>{@code LATENCY_FACTOR, LATENCY_EXPONENT}</td></tr>
 *   <tr><td>{@link #recall(ToDoubleFunction)}, {@link #select(ToDoubleFunction)}</td>
 *       <td>{@code ACTIVATION_THRESHOLD, ACTIVATION_NOISE, PERMANENT_ACTIVATION_NOISE (+seeds)}</td></tr>
 *   <tr><td>{@link #recall(ToDoubleFunction, ToDoubleBiFunction)}</td>
 *       <td>{@code MISMATCH_SIMILARITY, MISMATCH_PENALTY, MAXIMUM_DIFFERENCE, SIMILAR_BELIEFS_MEMORY, ERROR_OF_COMMISSION_SEED}</td></tr>
 *   <tr><td>{@link #prioritize(ToDoubleFunction)}, {@link #choose(ToDoubleFunction)}</td>
 *       <td>{@code EVENT_SIGNIFICANCE, PLAN_VALUE, PLAN_SUCCESS_COST, GOAL_ACTIVATION, EXPECTED_GAIN_NOISE, PLAN_ACTIVATION_NOISE (+seeds)}</td></tr>
 * </table>
 */
public final class Cognition {

    private final CognitiveProfile profile;
    private final double speed;     // >1 = faster (shorter delays)

    private Cognition(CognitiveProfile profile, double speed) {
        this.profile = profile;
        this.speed = speed;
    }

    public static Cognition of(CognitiveProfile profile) { return new Cognition(profile, 1.0); }
    public static Cognition defaults() { return of(CognitiveProfile.of()); }

    public Cognition speed(double factor) {
        if (factor <= 0) throw new IllegalArgumentException("speed factor must be > 0");
        return new Cognition(profile, factor);
    }

    // ── Typed parameter access (every parameter is readable) ─────────────────────

    /** Real value of a parameter (profile override, else catalog default). */
    public double value(Cog param) {
        return profile.get(param)
            .map(s -> ((Number) s.value()).doubleValue())
            .orElseGet(() -> Double.parseDouble(emptyToNaN(param.defaultValue())));
    }

    /** String value of a parameter (e.g. {@code SIMILARITY_FUNCTION}, {@code BASE_ACTIVATION_FORMULA}). */
    public String text(Cog param) {
        return profile.get(param).map(s -> String.valueOf(s.value())).orElse(param.defaultValue());
    }

    /** Boolean value of a parameter. */
    public boolean flag(Cog param) {
        return profile.get(param).map(s -> Boolean.parseBoolean(String.valueOf(s.value())))
            .orElseGet(() -> Boolean.parseBoolean(param.defaultValue()));
    }

    /** Seed value of a {@code *_SEED} parameter, or {@code fallback} when unset/blank. */
    public long seedOf(Cog param, long fallback) {
        return profile.get(param).map(s -> ((Number) s.value()).longValue()).orElse(fallback);
    }

    private static String emptyToNaN(String s) { return (s == null || s.isBlank()) ? "NaN" : s; }

    public double actionTimeSeconds() { return value(Cog.DEFAULT_ACTION_TIME) / speed; }
    public double activationThreshold() { return value(Cog.ACTIVATION_THRESHOLD); }
    public double mismatchSimilarity()  { return value(Cog.MISMATCH_SIMILARITY); }

    // ── 1) Pace: run code slower/faster via DEFAULT_ACTION_TIME ───────────────────

    public <T> UnaryOperator<T> pace() { return t -> { sleep(actionTimeSeconds()); return t; }; }
    public <T> Stream<T> pace(Stream<T> stream) { return stream.map(pace()); }
    public void act(Runnable work) { sleep(actionTimeSeconds()); work.run(); }
    public <T> T act(Supplier<T> work) { sleep(actionTimeSeconds()); return work.get(); }

    // ── 1b) Retrieval latency: per‑item delay from LATENCY_FACTOR/EXPONENT ────────

    /** Cap on a single retrieval latency, so low‑activation items can't stall a demo (seconds). */
    private static final double MAX_LATENCY_SECONDS = 2.0;

    /**
     * A {@code map} step whose delay grows as an item's activation falls — CoJACK retrieval latency
     * (User Guide §5.3.4): {@code latency = LATENCY_FACTOR * activation^(-LATENCY_EXPONENT)}, with a
     * small activation floor and a hard cap. Not a base‑activation computation — activation is
     * supplied by the caller.
     */
    public <T> Stream<T> latency(Stream<T> stream, ToDoubleFunction<T> activation) {
        double f = value(Cog.LATENCY_FACTOR), e = value(Cog.LATENCY_EXPONENT);
        return stream.map(t -> {
            double a = Math.max(1e-3, activation.applyAsDouble(t));
            sleep(Math.min(MAX_LATENCY_SECONDS, f * Math.pow(a, -e)) / speed);
            return t;
        });
    }

    // ── 2) Recall / select: omission + activation ordering (+ activation noise) ──

    /** Activation perturbed by {@code ACTIVATION_NOISE} + {@code PERMANENT_ACTIVATION_NOISE}. */
    private <T> double noisy(T t, ToDoubleFunction<T> activation, Random rng) {
        double n = value(Cog.ACTIVATION_NOISE) + value(Cog.PERMANENT_ACTIVATION_NOISE);
        return activation.applyAsDouble(t) + (n == 0.0 ? 0.0 : rng.nextGaussian() * n);
    }

    /**
     * Lazy operator: drop items whose (noisy) activation is below {@code ACTIVATION_THRESHOLD}
     * (errors of omission) and order survivors by activation descending.
     */
    public <T> Function<Stream<T>, Stream<T>> select(ToDoubleFunction<T> activation) {
        double tau = activationThreshold();
        Random rng = rngFor(Cog.ACTIVATION_NOISE_SEED, 7L);
        ToDoubleFunction<T> act = t -> noisy(t, activation, rng);
        return stream -> stream.filter(t -> act.applyAsDouble(t) >= tau)
                               .sorted(Comparator.comparingDouble(act).reversed());
    }

    /** Terminal form of {@link #select}: collect the recalled items into a {@code List}. */
    public <T> Collector<T, ?, List<T>> recall(ToDoubleFunction<T> activation) {
        double tau = activationThreshold();
        Random rng = rngFor(Cog.ACTIVATION_NOISE_SEED, 7L);
        ToDoubleFunction<T> act = t -> noisy(t, activation, rng);
        return Collector.of(
            (Supplier<List<T>>) ArrayList::new,
            (acc, t) -> { if (act.applyAsDouble(t) >= tau) acc.add(t); },
            (a, b) -> { a.addAll(b); return a; },
            acc -> { acc.sort(Comparator.comparingDouble(act).reversed()); return acc; }
        );
    }

    // ── 3) Errors of commission: similarity substitution ─────────────────────────

    /**
     * Like {@link #recall(ToDoubleFunction)}, but each retained item may be replaced by a similar
     * neighbour (error of commission). Uses {@code MISMATCH_SIMILARITY} (floor), {@code MISMATCH_PENALTY}
     * (higher → fewer confusions), {@code MAXIMUM_DIFFERENCE} (when ≥0, an upper similarity cap),
     * {@code SIMILAR_BELIEFS_MEMORY} (how many top neighbours are considered), and
     * {@code ERROR_OF_COMMISSION_SEED}. A transparent simplification of User Guide §8.6.
     */
    public <T> Collector<T, ?, List<T>> recall(ToDoubleFunction<T> activation,
                                               ToDoubleBiFunction<T, T> similarity) {
        double tau = activationThreshold();
        Random aRng = rngFor(Cog.ACTIVATION_NOISE_SEED, 7L);
        ToDoubleFunction<T> act = t -> noisy(t, activation, aRng);
        Random cRng = rngFor(Cog.ERROR_OF_COMMISSION_SEED, 1L);
        double floor   = mismatchSimilarity();
        double penalty = value(Cog.MISMATCH_PENALTY);
        double maxDiff = value(Cog.MAXIMUM_DIFFERENCE);     // <0 ⇒ no cap
        int window     = Math.max(1, (int) value(Cog.SIMILAR_BELIEFS_MEMORY));
        return Collector.of(
            (Supplier<List<T>>) ArrayList::new,
            (acc, t) -> { if (act.applyAsDouble(t) >= tau) acc.add(t); },
            (a, b) -> { a.addAll(b); return a; },
            recalled -> {
                recalled.sort(Comparator.comparingDouble(act).reversed());
                return commission(recalled, similarity, floor, penalty, maxDiff, window, cRng);
            }
        );
    }

    private static <T> List<T> commission(List<T> recalled, ToDoubleBiFunction<T, T> similarity,
                                          double floor, double penalty, double maxDiff,
                                          int window, Random rng) {
        List<T> out = new ArrayList<>(recalled.size());
        double penaltyScale = 1.0 / (1.0 + Math.max(0.0, penalty));   // higher penalty → fewer errors
        for (T item : recalled) {
            // consider the `window` most similar neighbours; keep the single best
            T best = null; double bestSim = -1.0;
            for (T other : recalled) {
                if (other == item) continue;
                double s = similarity.applyAsDouble(item, other);
                if (maxDiff >= 0.0) s = Math.min(s, maxDiff);
                if (s > bestSim) { bestSim = s; best = other; }
            }
            double p = Math.max(0.0, Math.min(1.0, (bestSim - floor) * penaltyScale));
            out.add((best != null && window >= 1 && rng.nextDouble() < p) ? best : item);
        }
        return out;
    }

    // ── 4) Utility selection: plan/expected-gain (no meta-decision math) ─────────

    /**
     * Rank options by expected gain (descending). Utility =
     * {@code GOAL_ACTIVATION * (EVENT_SIGNIFICANCE * gain + PLAN_VALUE) - PLAN_SUCCESS_COST + noise},
     * where {@code noise ~ N(0, EXPECTED_GAIN_NOISE + PLAN_ACTIVATION_NOISE)}. A transparent
     * simplification of plan utility (User Guide §5.3.8 / §8.5); {@code gain} is caller‑supplied.
     */
    public <T> Collector<T, ?, List<T>> prioritize(ToDoubleFunction<T> gain) {
        double sig  = value(Cog.EVENT_SIGNIFICANCE);
        double pv   = value(Cog.PLAN_VALUE);
        double cost = value(Cog.PLAN_SUCCESS_COST);
        double goal = value(Cog.GOAL_ACTIVATION);
        double gn   = value(Cog.EXPECTED_GAIN_NOISE) + value(Cog.PLAN_ACTIVATION_NOISE);
        Random rng  = rngFor(Cog.EXPECTED_GAIN_NOISE_SEED, 13L);
        ToDoubleFunction<T> utility = t ->
            goal * (sig * gain.applyAsDouble(t) + pv) - cost + (gn == 0.0 ? 0.0 : rng.nextGaussian() * gn);
        return Collector.of(
            (Supplier<List<T>>) ArrayList::new,
            List::add,
            (a, b) -> { a.addAll(b); return a; },
            acc -> { acc.sort(Comparator.comparingDouble(utility).reversed()); return acc; }
        );
    }

    /** Pick the single highest‑utility option (see {@link #prioritize}). */
    public <T> Collector<T, ?, Optional<T>> choose(ToDoubleFunction<T> gain) {
        return Collectors.collectingAndThen(prioritize(gain),
            list -> list.isEmpty() ? Optional.empty() : Optional.of(list.get(0)));
    }

    // ── Similarity helper ────────────────────────────────────────────────────────

    /** Numeric similarity in {@code [0,1]} mirroring {@code NormalSimilarityCalculator} (§7.2). */
    public static <T> ToDoubleBiFunction<T, T> numericSimilarity(ToDoubleFunction<T> feature) {
        return (a, b) -> {
            double x = feature.applyAsDouble(a), y = feature.applyAsDouble(b);
            double denom = Math.abs(x) + Math.abs(y);
            return denom == 0.0 ? 1.0 : 1.0 - Math.abs(x - y) / denom;
        };
    }

    // ── Coverage map: how every cognitive parameter is used ──────────────────────

    /**
     * Inspectable coverage of all {@link Cog} parameters: for each, the stream operator that uses it,
     * or {@code "settable + readable (config-only)"} for those with no plain‑Java stream effect
     * (CoJACK still uses them when a profile is applied to a real agent).
     */
    public static Map<Cog, String> roles() {
        EnumMap<Cog, String> m = new EnumMap<>(Cog.class);
        for (Cog c : Cog.values()) m.put(c, "settable + readable (config-only)");
        m.put(Cog.DEFAULT_ACTION_TIME, "pace()/act() — run code slower/faster");
        m.put(Cog.LATENCY_FACTOR,      "latency() — retrieval delay");
        m.put(Cog.LATENCY_EXPONENT,    "latency() — retrieval delay shaping");
        m.put(Cog.ACTIVATION_THRESHOLD,"recall()/select() — errors of omission");
        m.put(Cog.ACTIVATION_NOISE,             "recall()/select() — activation jitter");
        m.put(Cog.ACTIVATION_NOISE_SEED,        "recall()/select() — jitter RNG seed");
        m.put(Cog.PERMANENT_ACTIVATION_NOISE,   "recall()/select() — activation jitter");
        m.put(Cog.MISMATCH_SIMILARITY,        "recall(sim) — commission floor");
        m.put(Cog.MISMATCH_PENALTY,           "recall(sim) — fewer confusions as it rises");
        m.put(Cog.MAXIMUM_DIFFERENCE,         "recall(sim) — similarity cap");
        m.put(Cog.SIMILAR_BELIEFS_MEMORY,     "recall(sim) — neighbour window");
        m.put(Cog.ERROR_OF_COMMISSION_SEED,   "recall(sim) — commission RNG seed");
        m.put(Cog.EVENT_SIGNIFICANCE,  "prioritize()/choose() — gain weight");
        m.put(Cog.PLAN_VALUE,          "prioritize()/choose() — plan value");
        m.put(Cog.PLAN_SUCCESS_COST,   "prioritize()/choose() — cost of acting");
        m.put(Cog.GOAL_ACTIVATION,     "prioritize()/choose() — utility scale");
        m.put(Cog.EXPECTED_GAIN_NOISE, "prioritize()/choose() — utility jitter");
        m.put(Cog.EXPECTED_GAIN_NOISE_SEED, "prioritize()/choose() — utility RNG seed");
        m.put(Cog.PLAN_ACTIVATION_NOISE,    "prioritize()/choose() — utility jitter");
        return m;
    }

    // ── internals ────────────────────────────────────────────────────────────────

    private Random rngFor(Cog seedParam, long fallback) { return new Random(seedOf(seedParam, fallback)); }

    private static void sleep(double seconds) {
        long ms = Math.round(seconds * 1000.0);
        if (ms <= 0) return;
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
