package cojack4j;

import aos.jack.jak.agent.Agent;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The canonical stream "head": an ordered, keyed collection of {@link CognitiveSetting}s. This is a
 * first‑class value you can build, merge, inspect, persist, and stream.
 *
 * <p>Settings are keyed by CoJACK's own {@code "KEY"} / {@code "KEY/attribute"} addressing (the same
 * format {@code Configuration.getParameters()} returns), so adding a setting with the same address
 * replaces the previous one (last‑write‑wins). Insertion order is preserved for deterministic
 * application.
 *
 * <pre>{@code
 *   CognitiveProfile baseline = CognitiveProfile.of(Decay(0.12), Noise(0.05));
 *   CognitiveProfile fatigued = baseline.merge(CognitiveProfile.of(Decay(0.90), Latency(220)));
 *   fatigued.applyTo("sentry-1");          // by basename — plain Java, no JACK kernel / CatMan
 *   fatigued.stream().forEach(System.out::println);
 * }</pre>
 *
 * <p>Also a {@link Consumer}{@code <Agent>} so it can be applied across an agent stream:
 * {@code squad.stream().forEach(fatigued)}.
 */
public final class CognitiveProfile implements Iterable<CognitiveSetting>, Consumer<Agent> {

    private final LinkedHashMap<String, CognitiveSetting> settings;
    private final ApplyMode mode;
    private long tick = 0L;

    private CognitiveProfile(LinkedHashMap<String, CognitiveSetting> settings, ApplyMode mode) {
        this.settings = settings;
        this.mode = mode;
    }

    /** CoJACK address of a setting: {@code KEY} or {@code KEY/attribute}. */
    static String address(CognitiveSetting s) {
        return s.attribute() == null ? s.param().key() : s.param().key() + "/" + s.attribute();
    }

    // ── Construction ─────────────────────────────────────────────────────────────

    public static CognitiveProfile of(CognitiveSetting... settings) {
        Builder b = new Builder(ApplyMode.BASE);
        for (CognitiveSetting s : settings) b.add(s);
        return b.build();
    }

    public static CognitiveProfile of(Collection<CognitiveSetting> settings) {
        Builder b = new Builder(ApplyMode.BASE);
        settings.forEach(b::add);
        return b.build();
    }

    public static Builder builder()              { return new Builder(ApplyMode.BASE); }
    public static Builder builder(ApplyMode mode){ return new Builder(mode); }

    /** A new profile with {@code s} added (or replacing the same‑address setting). */
    public CognitiveProfile with(CognitiveSetting s) {
        LinkedHashMap<String, CognitiveSetting> copy = new LinkedHashMap<>(settings);
        copy.put(address(s), s);
        return new CognitiveProfile(copy, mode).at(tick);
    }

    /** A new profile = this overlaid with {@code other} (other wins on conflicts). */
    public CognitiveProfile merge(CognitiveProfile other) {
        LinkedHashMap<String, CognitiveSetting> copy = new LinkedHashMap<>(settings);
        copy.putAll(other.settings);
        return new CognitiveProfile(copy, mode).at(tick);
    }

    // ── Access ───────────────────────────────────────────────────────────────────

    public Optional<CognitiveSetting> get(Cog param)                 { return get(param, null); }
    public Optional<CognitiveSetting> get(Cog param, String attribute) {
        String key = attribute == null ? param.key() : param.key() + "/" + attribute;
        return Optional.ofNullable(settings.get(key));
    }

    public Collection<CognitiveSetting> settings() { return List.copyOf(settings.values()); }
    public Stream<CognitiveSetting> stream()        { return settings.values().stream(); }
    @Override public Iterator<CognitiveSetting> iterator() { return settings().iterator(); }
    public int size()         { return settings.size(); }
    public boolean isEmpty()  { return settings.isEmpty(); }
    public ApplyMode mode()   { return mode; }

    /** Tick used when applying (relevant for {@link ApplyMode#OVERRIDE}); returns {@code this}. */
    public CognitiveProfile at(long tick) { this.tick = tick; return this; }

    // ── Application ──────────────────────────────────────────────────────────────

    /** Apply to a live JACK {@link Agent} (uses {@code AgentConfiguration.getValueCalculator}). */
    @Override public void accept(Agent agent) {
        for (CognitiveSetting s : settings.values()) {
            s.applyTo(CoJackRuntime.resolve(agent, s.param(), s.attribute()), mode, tick);
        }
    }

    /** Alias for {@link #accept(Agent)} that reads fluently. */
    public void applyTo(Agent agent) { accept(agent); }

    /** Apply by agent basename — no {@code Agent} object, no JACK kernel. Requires CoJACK config loaded. */
    public void applyTo(String agentBasename) { applyTo(agentBasename, null); }

    /** Apply by agent basename and Java class name (for class‑scoped config groups). */
    public void applyTo(String agentBasename, String agentClass) {
        for (CognitiveSetting s : settings.values()) {
            s.applyTo(CoJackRuntime.resolveByName(agentBasename, agentClass, s.param(), s.attribute()), mode, tick);
        }
    }

    // ── Persistence (presets, parameter sweeps) ──────────────────────────────────

    /** Save as a {@code .properties} preset ({@code address = value}); type is recovered from {@link Cog}. */
    public void save(Path file) {
        Properties p = new Properties();
        for (var e : settings.entrySet()) p.setProperty(e.getKey(), String.valueOf(e.getValue().value()));
        try (var out = Files.newOutputStream(file)) {
            p.store(out, "CoJACK4J cognitive profile (mode=" + mode + ")");
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to save profile to " + file, ex);
        }
    }

    /** Load a {@code .properties} preset written by {@link #save}. */
    public static CognitiveProfile load(Path file) {
        Properties p = new Properties();
        try (var in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException ex) {
            throw new UncheckedIOException("Failed to load profile from " + file, ex);
        }
        Builder b = new Builder(ApplyMode.BASE);
        for (String address : p.stringPropertyNames()) {
            b.add(parse(address, p.getProperty(address)));
        }
        return b.build();
    }

    /** Reconstruct a setting from a {@code KEY[/attr] = value} entry, typing it via the catalog. */
    private static CognitiveSetting parse(String address, String value) {
        int slash = address.indexOf('/');
        String keyPart = slash < 0 ? address : address.substring(0, slash);
        String attr    = slash < 0 ? null     : address.substring(slash + 1);
        Cog param = Cog.valueOf(keyPart);
        Cog.Attributed scope = attr == null ? null : param.of(attr);
        return switch (param.type()) {
            case DOUBLE  -> attr == null ? param.set(Double.parseDouble(value)) : scope.set(Double.parseDouble(value));
            case BOOLEAN -> attr == null ? param.set(Boolean.parseBoolean(value)) : scope.set(Boolean.parseBoolean(value));
            case LONG    -> param.seed(Long.parseLong(value));
            case STRING  -> attr == null ? param.set(value) : scope.set(value);
        };
    }

    @Override public String toString() { return "CognitiveProfile" + settings.values(); }

    // ── Mutable accumulator for the CoJack4J collectors ──────────────────────────

    static final class Builder {
        private final LinkedHashMap<String, CognitiveSetting> acc = new LinkedHashMap<>();
        private final ApplyMode mode;
        Builder(ApplyMode mode) { this.mode = mode; }
        void add(CognitiveSetting s) { acc.put(address(s), s); }
        Builder merge(Builder other) { acc.putAll(other.acc); return this; }
        CognitiveProfile build()     { return new CognitiveProfile(new LinkedHashMap<>(acc), mode); }
        // kept for callers that previously consumed a List view
        List<CognitiveSetting> values() { return new ArrayList<>(acc.values()); }
    }
}
