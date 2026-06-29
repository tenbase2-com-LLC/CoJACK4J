package cojack4j.examples;

import cojack4j.Cog;
import cojack4j.Cognition;
import cojack4j.CognitiveProfile;

import java.util.List;

import static cojack4j.CognitiveParameters.*;

/**
 * The smallest useful CoJACK4J app: build a cognitive profile, then show two effects on a plain
 * Java stream — pacing by {@code DEFAULT_ACTION_TIME}, and threshold recall by
 * {@code ACTIVATION_THRESHOLD}. No agent, no kernel, no GUI. Just run it.
 */
public class QuickStart {

    record Item(String name, double salience) {}

    public static void main(String[] args) {
        List<Item> items = List.of(
            new Item("alpha",   0.9),
            new Item("bravo",   0.2),   // faint
            new Item("charlie", 0.6),
            new Item("delta",   0.1),   // faint
            new Item("echo",    0.7));

        System.out.println("CoJACK4J QuickStart\n");

        // 1) Pace a stream: DEFAULT_ACTION_TIME controls how fast the code runs.
        Cognition slow = Cognition.of(CognitiveProfile.of(DefaultAction(0.10)));   // 100 ms / item
        long t = System.nanoTime();
        slow.pace(items.stream()).forEach(i -> {});
        System.out.printf("Paced %d items at 0.10s each -> %d ms%n",
            items.size(), (System.nanoTime() - t) / 1_000_000);

        Cognition fast = slow.speed(4);                                            // 4x faster
        t = System.nanoTime();
        fast.pace(items.stream()).forEach(i -> {});
        System.out.printf("Same stream at speed(4x)     -> %d ms%n%n",
            (System.nanoTime() - t) / 1_000_000);

        // 2) Recall: keep items at/above the activation threshold, ordered by activation.
        Cognition mind = Cognition.of(CognitiveProfile.of(param(Cog.ACTIVATION_THRESHOLD, 0.5)));
        List<Item> recalled = items.stream().collect(mind.recall(Item::salience));
        System.out.println("Recalled (threshold 0.5): "
            + recalled.stream().map(Item::name).toList());
        System.out.println("(faint items below 0.5 were dropped - errors of omission)");
    }
}
