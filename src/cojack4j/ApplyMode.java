package cojack4j;

/**
 * How a {@link CognitiveSetting} is written to a live agent.
 *
 * <p>See the design doc (§2.1) for the {@code setBase} vs {@code setValueAt} rationale.
 */
public enum ApplyMode {

    /**
     * Default. Redefine the parameter's configuration <em>baseline</em> via
     * {@code ValueCalculator.setBase(value, tick)} at tick {@code 0}. CoJACK moderators
     * continue to compute the live value on top of the new base.
     */
    BASE,

    /**
     * Force the parameter's <em>current</em> value via
     * {@code ValueCalculator.setValueAt(value, tick)} at the supplied tick. This
     * <strong>locks</strong> the parameter (moderation suspended) until it is released
     * with {@code setLocked(false, tick)}. Use for deliberate mid‑run overrides.
     */
    OVERRIDE
}
