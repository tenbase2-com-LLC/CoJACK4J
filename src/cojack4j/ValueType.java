package cojack4j;

/**
 * The Java type a CoJACK cognitive parameter carries. Determines which
 * {@code ValueCalculator} setter/getter overload is used when a
 * {@link CognitiveSetting} is applied to or read from an agent.
 */
public enum ValueType {
    /** Real‑valued parameter (the common case): {@code setBase(double,long)} etc. */
    DOUBLE,
    /** String‑valued parameter, e.g. {@code SIMILARITY_FUNCTION}, {@code BASE_ACTIVATION_FORMULA}. */
    STRING,
    /** Boolean‑valued parameter (e.g. the unused {@code PARTIAL_MATCHING}). */
    BOOLEAN,
    /** RNG seed: an integral value transported through CoJACK as a string. */
    LONG
}
