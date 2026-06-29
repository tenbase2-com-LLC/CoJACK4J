package cojack4j;

import java.util.Objects;

/**
 * An immutable, stream‑friendly cognitive‑parameter setting: a ({@link Cog parameter},
 * optional attribute, value) triple. These are the elements that flow through a
 * {@code Stream<CognitiveSetting>} and are applied to an agent by the {@link CoJack4J}
 * collectors.
 *
 * <p>Create via {@link CognitiveParameters} (friendly factories) or {@link Cog#set}.
 */
public final class CognitiveSetting {

    private final Cog param;
    private final String attribute;   // nullable
    private final Object value;       // Double | String | Boolean | Long
    private final ValueType valueType;

    CognitiveSetting(Cog param, String attribute, Object value, ValueType valueType) {
        this.param = Objects.requireNonNull(param, "param");
        this.attribute = attribute;
        this.value = Objects.requireNonNull(value, "value");
        this.valueType = Objects.requireNonNull(valueType, "valueType");
        validate();
    }

    public Cog param()           { return param; }
    /** Optional class simple name for a per‑type override, or {@code null}. */
    public String attribute()    { return attribute; }
    public Object value()        { return value; }
    public ValueType valueType() { return valueType; }

    /**
     * Coherence checks so a malformed pipeline fails fast rather than at the AOS boundary:
     * <ul>
     *   <li>attribute only on parameters that accept one;</li>
     *   <li>value type must match the parameter's declared type (STRING accepts any coercion);</li>
     *   <li>conservative non‑negativity for physically non‑negative parameters
     *       (see {@link Cog#nonNegative()}). Signed/level/threshold parameters are left unchecked
     *       because their valid range is model‑dependent.</li>
     * </ul>
     */
    private void validate() {
        if (attribute != null && !param.acceptsAttribute()) {
            throw new IllegalArgumentException(param.key() + " does not accept an attribute");
        }
        if (param.type() != ValueType.STRING && valueType != param.type()) {
            throw new IllegalArgumentException(
                param.key() + " expects " + param.type() + " but got " + valueType);
        }
        if (valueType == ValueType.DOUBLE) {
            double v = ((Number) value).doubleValue();
            if (Double.isNaN(v) || Double.isInfinite(v)) {
                throw new IllegalArgumentException(param.key() + " value must be finite, got " + v);
            }
            if (param.nonNegative() && v < 0.0) {
                throw new IllegalArgumentException(param.key() + " must be >= 0, got " + v);
            }
        }
    }

    /**
     * Apply this setting to {@code calc} at {@code tick} using {@code mode}. Seeds and longs
     * travel to CoJACK as text. {@link CoJackRuntime.Handle} owns the {@code ValueCalculator}
     * dispatch (setBase vs setValueAt).
     */
    void applyTo(CoJackRuntime.Handle calc, ApplyMode mode, long tick) {
        switch (valueType) {
            case DOUBLE  -> calc.set(mode, ((Number) value).doubleValue(), tick);
            case BOOLEAN -> calc.set(mode, (Boolean) value, tick);
            case STRING  -> calc.set(mode, String.valueOf(value), tick);
            case LONG    -> calc.set(mode, String.valueOf(value), tick);
        }
    }

    @Override public String toString() {
        return param.key() + (attribute == null ? "" : "[" + attribute + "]") + "=" + value;
    }
}
