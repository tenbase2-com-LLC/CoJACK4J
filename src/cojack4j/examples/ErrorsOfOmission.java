package cojack4j.examples;

import cojack4j.Cog;
import cojack4j.Cognition;
import cojack4j.CognitiveProfile;

import java.util.List;

import static cojack4j.CognitiveParameters.*;

/**
 * Errors of omission — failing to recall something that is there.
 *
 * <p>{@code recall(activationFn)} keeps only items whose activation is at or above
 * {@code ACTIVATION_THRESHOLD} and orders them by activation. Raising the threshold drops more
 * low-activation items: they are simply not remembered.
 */
public class ErrorsOfOmission {

    record Memory(String name, double activation) {}

    static final List<Memory> MEMORIES = List.of(
        new Memory("keys",     0.90),
        new Memory("wallet",   0.65),
        new Memory("phone",    0.80),
        new Memory("umbrella", 0.30),
        new Memory("passport", 0.15));

    public static void main(String[] args) {
        System.out.println("Errors of omission (ACTIVATION_THRESHOLD)\n");
        System.out.println("memories: " + MEMORIES.stream().map(Memory::name).toList() + "\n");

        for (double tau : new double[] { 0.0, 0.40, 0.70 }) {
            Cognition cog = Cognition.of(CognitiveProfile.of(param(Cog.ACTIVATION_THRESHOLD, tau)));
            List<Memory> recalled = MEMORIES.stream().collect(cog.recall(Memory::activation));
            List<Memory> missed   = MEMORIES.stream().filter(m -> !recalled.contains(m)).toList();
            System.out.printf("threshold %.2f%n", tau);
            System.out.println("  recalled: " + names(recalled));
            System.out.println("  omitted : " + names(missed) + "  <- errors of omission");
            System.out.println();
        }
        System.out.println("Higher ACTIVATION_THRESHOLD => more is forgotten.");
    }

    private static List<String> names(List<Memory> ms) { return ms.stream().map(Memory::name).toList(); }
}
