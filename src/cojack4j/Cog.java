package cojack4j;

import java.util.EnumSet;
import java.util.Set;

/**
 * The complete catalog of CoJACK cognitive parameters (CoJACK 1.1.3).
 *
 * <p>Each constant carries its CoJACK string {@code key}, its {@link ValueType}, whether it is
 * {@code moderatable}, whether it {@code acceptsAttribute} (an optional class <em>simple name</em>
 * used for per‑type overrides), its documented default, and a short description.
 *
 * <p>Source of truth: {@code data/cojack_cognitive.xml} and the CoJACK User Guide §8.8.3.
 *
 * <p>Build a {@link CognitiveSetting} from a constant:
 * <pre>{@code
 *   Cog.DECAY_RATE.set(0.12);                 // generic, no attribute
 *   Cog.PLAN_VALUE.of("EngagePlan").set(5.0); // per‑type override via attribute
 * }</pre>
 */
public enum Cog {

    // ── Activation / memory decay ────────────────────────────────────────────────
    ACTIVATION_NOISE                ("ACTIVATION_NOISE",                ValueType.DOUBLE,  true,  false, "0.001",  "Base activation, cognitive delays"),
    ACTIVATION_NOISE_SEED           ("ACTIVATION_NOISE_SEED",           ValueType.LONG,    false, false, "",       "RNG seed for activation noise"),
    ACTIVATION_THRESHOLD            ("ACTIVATION_THRESHOLD",            ValueType.DOUBLE,  true,  false, "0.0",    "\"Tau\" — errors of omission of beliefs"),
    BASE_ACTIVATION_FORMULA         ("BASE_ACTIVATION_FORMULA",         ValueType.STRING,  false, false, "",       "Formula for base activation"),
    BASE_LEVEL_ACTIVATION           ("BASE_LEVEL_ACTIVATION",           ValueType.DOUBLE,  false, false, "0.5",    "Base activation"),
    BASE_LEVEL_CONSTANT             ("BASE_LEVEL_CONSTANT",             ValueType.DOUBLE,  true,  false, "0.01",   "Base activation"),
    DECAY_RATE                      ("DECAY_RATE",                      ValueType.DOUBLE,  true,  false, "0.75",   "Base activation (memory decay)"),
    K_DEPTH                         ("K_DEPTH",                         ValueType.DOUBLE,  false, false, "2.0",    "Max accesses in base‑activation computation"),
    PERMANENT_ACTIVATION_NOISE      ("PERMANENT_ACTIVATION_NOISE",      ValueType.DOUBLE,  true,  false, "0.001",  "Base activation, cognitive delays"),
    PERMANENT_ACTIVATION_NOISE_SEED ("PERMANENT_ACTIVATION_NOISE_SEED", ValueType.LONG,    false, false, "",       "RNG seed for permanent activation noise"),

    // ── Source activation ────────────────────────────────────────────────────────
    GOAL_ACTIVATION                 ("GOAL_ACTIVATION",                 ValueType.DOUBLE,  true,  true,  "1.0",    "Source activation (optionally per event class)"),
    MAXIMUM_ASSOCIATIVE_STRENGTH    ("MAXIMUM_ASSOCIATIVE_STRENGTH",    ValueType.DOUBLE,  true,  false, "0.0",    "Source activation"),
    EVENT_SOURCE_SCALING_FACTOR     ("EVENT_SOURCE_SCALING_FACTOR",     ValueType.DOUBLE,  false, false, "0.0",    "Intention activation level (priority)"),

    // ── Retrieval latency ────────────────────────────────────────────────────────
    LATENCY_FACTOR                  ("LATENCY_FACTOR",                  ValueType.DOUBLE,  true,  false, "0.05",   "Retrieval latency delay"),
    LATENCY_EXPONENT                ("LATENCY_EXPONENT",                ValueType.DOUBLE,  true,  false, "1.0",    "Retrieval latency delay"),

    // ── Cognitive action time ────────────────────────────────────────────────────
    DEFAULT_ACTION_TIME             ("DEFAULT_ACTION_TIME",             ValueType.DOUBLE,  true,  true,  "0.050",  "Cognitive delays; attribute \"Belief\" = belief‑modification delay"),

    // ── Similarity / errors of commission ────────────────────────────────────────
    SIMILARITY_FUNCTION             ("SIMILARITY_FUNCTION",             ValueType.STRING,  false, true,  "aos.cojack.base.NormalSimilarityCalculator", "Similarity computation (optionally per beliefset class)"),
    SIMILAR_BELIEFS_MEMORY          ("SIMILAR_BELIEFS_MEMORY",          ValueType.DOUBLE,  false, false, "2.0",    "Similarity computation storage"),
    MAXIMUM_DIFFERENCE              ("MAXIMUM_DIFFERENCE",              ValueType.DOUBLE,  true,  true,  "-1.0",   "Similarity computation (optionally per belief class)"),
    MISMATCH_SIMILARITY             ("MISMATCH_SIMILARITY",             ValueType.DOUBLE,  false, true,  "0.0",    "Similarity computation (optionally per belief class)"),
    MISMATCH_PENALTY                ("MISMATCH_PENALTY",                ValueType.DOUBLE,  true,  false, "1.0",    "Errors of commission"),
    ERROR_OF_COMMISSION_SEED        ("ERROR_OF_COMMISSION_SEED",        ValueType.LONG,    false, false, "",       "RNG seed for errors of commission"),

    // ── Plan utility / expected gain ─────────────────────────────────────────────
    EXPECTED_GAIN_NOISE             ("EXPECTED_GAIN_NOISE",             ValueType.DOUBLE,  true,  false, "1.0",    "Plan utility"),
    EXPECTED_GAIN_NOISE_SEED        ("EXPECTED_GAIN_NOISE_SEED",        ValueType.LONG,    false, false, "",       "RNG seed for expected‑gain noise"),
    EVENT_SIGNIFICANCE              ("EVENT_SIGNIFICANCE",              ValueType.DOUBLE,  true,  true,  "20",     "Plan utility (optionally per event class)"),
    PLAN_VALUE                      ("PLAN_VALUE",                      ValueType.DOUBLE,  true,  true,  "0",      "Plan utility — value of a plan (optionally per plan class)"),
    PLAN_SUCCESS_COST               ("PLAN_SUCCESS_COST",               ValueType.DOUBLE,  true,  true,  "10",     "Plan utility — first computation (optionally per plan class)"),
    PLAN_ACTIVATION_NOISE           ("PLAN_ACTIVATION_NOISE",           ValueType.DOUBLE,  true,  false, "0.001",  "Plan activation"),
    PLAN_PERMANENT_ACTIVATION_NOISE ("PLAN_PERMANENT_ACTIVATION_NOISE", ValueType.DOUBLE,  true,  false, "0.001",  "Plan activation"),

    // ── Present in config but NOT used by CoJACK 1.1.3 (kept for completeness) ────
    /** @deprecated Not used by CoJACK 1.1.3 (no error of commission unless SIMILARITY_FUNCTION is defined). */
    @Deprecated PARTIAL_MATCHING        ("PARTIAL_MATCHING",        ValueType.BOOLEAN, false, false, "false", "Unused in 1.1.3"),
    /** @deprecated Not used by CoJACK 1.1.3 (see plan‑utility computation, User Guide §8.4). */
    @Deprecated PLAN_SUCCESS_PROBABILITY("PLAN_SUCCESS_PROBABILITY",ValueType.DOUBLE,  false, false, "1.0",   "Unused in 1.1.3"),
    /** @deprecated Superseded by the per‑noise *_SEED parameters. */
    @Deprecated RANDOM_SEED             ("RANDOM_SEED",             ValueType.LONG,    false, false, "",      "Legacy global RNG seed");

    private final String key;
    private final ValueType type;
    private final boolean moderatable;
    private final boolean acceptsAttribute;
    private final String defaultValue;
    private final String description;

    Cog(String key, ValueType type, boolean moderatable, boolean acceptsAttribute,
        String defaultValue, String description) {
        this.key = key;
        this.type = type;
        this.moderatable = moderatable;
        this.acceptsAttribute = acceptsAttribute;
        this.defaultValue = defaultValue;
        this.description = description;
    }

    /**
     * Parameters that are physically non‑negative (times, latency, noise magnitudes, costs,
     * memory sizes, significance, penalty). Used for a conservative range check in
     * {@link CognitiveSetting}. Deliberately excludes signed/level parameters
     * (e.g. {@code PLAN_VALUE}, {@code MAXIMUM_DIFFERENCE}, {@code ACTIVATION_THRESHOLD},
     * {@code BASE_LEVEL_ACTIVATION}) whose valid range is model‑dependent.
     */
    private static final Set<Cog> NON_NEGATIVE = EnumSet.of(
        ACTIVATION_NOISE, PERMANENT_ACTIVATION_NOISE, PLAN_ACTIVATION_NOISE,
        PLAN_PERMANENT_ACTIVATION_NOISE, EXPECTED_GAIN_NOISE,
        BASE_LEVEL_CONSTANT, DECAY_RATE, K_DEPTH,
        LATENCY_FACTOR, LATENCY_EXPONENT, DEFAULT_ACTION_TIME,
        PLAN_SUCCESS_COST, EVENT_SIGNIFICANCE, GOAL_ACTIVATION,
        MAXIMUM_ASSOCIATIVE_STRENGTH, MISMATCH_PENALTY,
        SIMILAR_BELIEFS_MEMORY);

    /** True if a real value for this parameter must be {@code >= 0}. */
    public boolean nonNegative() { return NON_NEGATIVE.contains(this); }

    /** CoJACK string key, e.g. {@code "DECAY_RATE"}. */
    public String key()              { return key; }
    public ValueType type()          { return type; }
    public boolean moderatable()     { return moderatable; }
    public boolean acceptsAttribute(){ return acceptsAttribute; }
    public String defaultValue()     { return defaultValue; }
    public String description()      { return description; }

    // ── Setting factories ────────────────────────────────────────────────────────

    /** A real‑valued setting with no attribute. */
    public CognitiveSetting set(double value) {
        return new CognitiveSetting(this, null, value, ValueType.DOUBLE);
    }

    /** A string‑valued setting with no attribute. */
    public CognitiveSetting set(String value) {
        return new CognitiveSetting(this, null, value, ValueType.STRING);
    }

    /** A boolean‑valued setting with no attribute. */
    public CognitiveSetting set(boolean value) {
        return new CognitiveSetting(this, null, value, ValueType.BOOLEAN);
    }

    /** A seed setting with no attribute. */
    public CognitiveSetting seed(long value) {
        return new CognitiveSetting(this, null, value, ValueType.LONG);
    }

    /**
     * Scope subsequent {@code set(...)} to a class simple name (per‑type override),
     * e.g. {@code Cog.PLAN_VALUE.of("EngagePlan").set(5.0)}.
     *
     * @throws IllegalArgumentException if this parameter does not accept an attribute
     */
    public Attributed of(String attribute) {
        if (!acceptsAttribute) {
            throw new IllegalArgumentException(key + " does not accept an attribute");
        }
        return new Attributed(this, attribute);
    }

    /** Attribute‑scoped builder produced by {@link Cog#of(String)}. */
    public record Attributed(Cog param, String attribute) {
        public CognitiveSetting set(double value)  { return new CognitiveSetting(param, attribute, value, ValueType.DOUBLE);  }
        public CognitiveSetting set(String value)  { return new CognitiveSetting(param, attribute, value, ValueType.STRING);  }
        public CognitiveSetting set(boolean value) { return new CognitiveSetting(param, attribute, value, ValueType.BOOLEAN); }
    }
}
