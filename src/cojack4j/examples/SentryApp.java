package cojack4j.examples;

import cojack4j.CoJack4J;
import cojack4j.Cog;
import cojack4j.Cognition;
import cojack4j.CognitiveProfile;

import java.util.List;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import java.util.stream.LongStream;

import static cojack4j.CognitiveParameters.*;

/**
 * Sample CoJACK4J application - a plain Java {@code main}, no JACK kernel, no agent.
 *
 * <p>A sentry triages a stream of radar contacts under a cognitive profile. The same code is run
 * twice: once "alert" and once "fatigued" (built by {@link CognitiveProfile#merge merging} a fatigue
 * overlay), to show how the cognitive parameters change perception, speed, memory errors and choice.
 *
 * <p>Run:
 * <pre>
 *   java -cp "build/classes;.;%COJACK_LIBS%" cojack4j.examples.SentryApp
 * </pre>
 * (Put the project root on the classpath so the optional "real CoJACK engine" step can load
 * {@code data/cojack.xml}; it is skipped gracefully if absent.)
 */
public class SentryApp {

    /** A radar contact. {@code salience} drives activation; {@code range} is the feature used for
     *  similarity (confusion) and threat (closer = worse). */
    record Contact(String id, String kind, double salience, double range) {}

    static final List<Contact> CONTACTS = List.of(
        new Contact("C1", "drone",   0.80, 12.0),
        new Contact("C2", "echo",    0.30, 55.0),
        new Contact("C3", "missile", 0.95, 11.5),   // close in range to C1 -> confusable
        new Contact("C4", "convoy",  0.45, 40.0),
        new Contact("C5", "clutter", 0.20, 80.0));

    // closer contacts are higher threat
    static final ToDoubleFunction<Contact> THREAT = c -> 100.0 / c.range();

    public static void main(String[] args) {
        System.out.println("=== CoJACK4J Sentry - cognitive contact triage ===\n");

        // The "head": a profile assembled from cognitive parameters (the data structure).
        CognitiveProfile alert = CognitiveProfile.of(
            DefaultAction(0.04),                       // 40 ms per perceptual action
            Latency(0.05),                             // retrieval latency factor
            param(Cog.ACTIVATION_THRESHOLD, 0.35),     // notice salience >= 0.35
            Noise(0.02),                               // a little activation noise
            param(Cog.MISMATCH_SIMILARITY, 0.0),       // confusion possible above this floor
            param(Cog.EVENT_SIGNIFICANCE, 1.0));       // gain weighting for prioritisation

        runShift("ALERT", Cognition.of(alert));

        // Fatigue = the same profile with an overlay merged in (last-write-wins).
        CognitiveProfile fatigued = alert.merge(CognitiveProfile.of(
            DefaultAction(0.12),                       // 3x slower per action
            param(Cog.ACTIVATION_THRESHOLD, 0.60),     // misses more (errors of omission)
            Noise(0.05)));                             // shakier

        runShift("FATIGUED", Cognition.of(fatigued));

        // Optional: push the alert profile onto the REAL CoJACK engine, by agent name (no agent obj).
        bridgeToRealEngine(alert);
    }

    private static void runShift(String label, Cognition cog) {
        System.out.println("---- " + label + " ----");
        System.out.printf("  action_time=%.2fs  threshold=%.2f  noise=%.2f  latency_factor=%.2f%n",
            cog.value(Cog.DEFAULT_ACTION_TIME), cog.value(Cog.ACTIVATION_THRESHOLD),
            cog.value(Cog.ACTIVATION_NOISE), cog.value(Cog.LATENCY_FACTOR));

        // Perceive: cognition takes time (action time + retrieval latency per contact).
        long t0 = System.nanoTime();
        cog.latency(cog.pace(CONTACTS.stream()), Contact::salience).forEach(c -> {});
        long perceiveMs = (System.nanoTime() - t0) / 1_000_000;
        System.out.printf("  perceived %d contacts in %d ms%n", CONTACTS.size(), perceiveMs);

        // Recall: drop below-threshold contacts (errors of omission), order by activation.
        List<Contact> recalled = CONTACTS.stream().collect(cog.recall(Contact::salience));
        System.out.println("  noticed : " + ids(recalled));
        System.out.println("  missed  : " + ids(CONTACTS.stream()
            .filter(c -> !recalled.contains(c)).toList()) + "  (errors of omission)");

        // Commission: similar contacts may be confused for one another.
        List<Contact> confused = CONTACTS.stream()
            .collect(cog.recall(Contact::salience, Cognition.numericSimilarity(Contact::range)));
        String conf = describeConfusion(recalled, confused);
        if (!conf.isEmpty()) System.out.println("  confusion: " + conf + "  (errors of commission)");

        // Decide: prioritise by expected gain (threat), choose one to engage.
        Optional<Contact> target = recalled.stream().collect(cog.choose(THREAT));
        System.out.println("  ENGAGE  : " + target.map(c -> c.id() + " " + c.kind()).orElse("(nothing)"));
        System.out.println();
    }

    private static void bridgeToRealEngine(CognitiveProfile alert) {
        System.out.println("---- real CoJACK engine (by name, no agent) ----");
        try {
            CoJack4J.init("data/cojack.xml");
            alert.applyTo("sentry-1");
            double at = CoJack4J.sample("sentry-1", Cog.DEFAULT_ACTION_TIME, LongStream.of(0))
                                .findFirst().orElseThrow();
            System.out.printf("  sentry-1 DEFAULT_ACTION_TIME on the live engine = %.3f s%n", at);
        } catch (RuntimeException e) {
            System.out.println("  skipped (data/cojack.xml not on classpath): " + e.getMessage());
        }
    }

    private static List<String> ids(List<Contact> cs) { return cs.stream().map(Contact::id).toList(); }

    private static String describeConfusion(List<Contact> clean, List<Contact> confused) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(clean.size(), confused.size()); i++) {
            if (clean.get(i) != confused.get(i)) {
                sb.append(clean.get(i).id()).append("->").append(confused.get(i).id()).append(' ');
            }
        }
        return sb.toString().trim();
    }
}
