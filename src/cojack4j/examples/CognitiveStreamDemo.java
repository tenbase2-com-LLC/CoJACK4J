package cojack4j.examples;

import cojack4j.CoJack4J;
import cojack4j.Cog;
import cojack4j.Cognition;
import cojack4j.CognitiveProfile;

import java.util.List;
import java.util.stream.LongStream;

import static cojack4j.CognitiveParameters.*;

/**
 * A plain‑old‑Java {@code main} demonstrating CoJACK4J cognitive effects on ordinary streams —
 * no JACK kernel, no agent. Run with the project root on the classpath (for the by‑name config step).
 */
public class CognitiveStreamDemo {

    /** A trivial domain element with an activation level and a numeric feature. */
    record Belief(String name, double activation, double feature) {}

    public static void main(String[] args) {
        // ── 1) Run code slower/faster via DEFAULT_ACTION_TIME ───────────────────
        CognitiveProfile slow = CognitiveProfile.of(DefaultAction(0.05));   // 50 ms / item
        Cognition cog = Cognition.of(slow);

        List<Integer> work = List.of(1, 2, 3, 4, 5);

        long t0 = System.nanoTime();
        cog.pace(work.stream()).forEach(i -> {});
        long slowMs = (System.nanoTime() - t0) / 1_000_000;

        t0 = System.nanoTime();
        cog.speed(5).pace(work.stream()).forEach(i -> {});   // 5x faster
        long fastMs = (System.nanoTime() - t0) / 1_000_000;

        System.out.printf("pace: 5 items @ DEFAULT_ACTION_TIME=0.05s -> %d ms; at speed(5x) -> %d ms%n",
                slowMs, fastMs);

        // ── 2) Recall with threshold (errors of omission) + activation ordering ──
        CognitiveProfile mind = CognitiveProfile.of(param(Cog.ACTIVATION_THRESHOLD, 0.30));
        Cognition recall = Cognition.of(mind);

        List<Belief> beliefs = List.of(
            new Belief("faint",   0.10, 10),
            new Belief("strong",  0.90, 11),
            new Belief("medium",  0.50, 40),
            new Belief("weak",    0.25, 12),
            new Belief("clear",   0.70, 90));

        List<Belief> recalled = beliefs.stream().collect(recall.recall(Belief::activation));
        System.out.println("recall (tau=0.30, ordered by activation): "
            + recalled.stream().map(Belief::name).toList());   // drops faint & weak

        // ── 3) Errors of commission via similarity ──────────────────────────────
        CognitiveProfile confusable = CognitiveProfile.of(
            param(Cog.ACTIVATION_THRESHOLD, 0.30),
            param(Cog.MISMATCH_SIMILARITY, 0.0));              // floor 0 -> confusion possible
        Cognition cc = Cognition.of(confusable);

        var similarity = Cognition.<Belief>numericSimilarity(Belief::feature);
        List<Belief> withErrors = beliefs.stream().collect(cc.recall(Belief::activation, similarity));
        System.out.println("recall + commission errors: "
            + withErrors.stream().map(Belief::name).toList());
        // 'strong'(11) and 'weak'(12) features are very close -> a substitution may occur.

        // ── 4) Push a parameter onto the real CoJACK engine, by name (no agent) ──
        try {
            CoJack4J.init("data/cojack.xml");
            CognitiveProfile.of(Decay(0.12), DefaultAction(0.20)).applyTo("sentry-1");
            double decay = CoJack4J.sample("sentry-1", Cog.DECAY_RATE, LongStream.of(0))
                                   .findFirst().orElseThrow();
            System.out.printf("by-name apply: sentry-1 DECAY_RATE now = %.3f (was default 0.75)%n", decay);
        } catch (RuntimeException e) {
            System.out.println("by-name apply skipped (config not on classpath): " + e.getMessage());
        }
    }
}
