package cojack4j.examples;

import cojack4j.Cognition;
import cojack4j.CognitiveProfile;

import java.util.List;
import java.util.stream.Stream;

import static cojack4j.CognitiveParameters.*;

/**
 * An example stream where each element runs a real piece of code, paced by DEFAULT_ACTION_TIME.
 * The {@code .map(cog.pace())} step inserts a cognitive delay before each item, so the same work
 * runs slower or faster purely by changing the parameter.
 */
public class PacedWork {

    public static void main(String[] args) {
        List<Integer> numbers = List.of(2, 3, 4, 5, 6);

        // 0.30 s of "thinking" before each item is processed.
        Cognition cog = Cognition.of(CognitiveProfile.of(DefaultAction(0.30)));

        long start = System.currentTimeMillis();

        Stream<Integer> pipeline = numbers.stream()
            .map(cog.pace())                 // <-- cognitive delay per element (the slowdown)
            .map(n -> {                      // <-- your actual code runs here, per element
                int square = n * n;
                long at = System.currentTimeMillis() - start;
                System.out.printf("  [t=%4d ms] processed %d -> %d%n", at, n, square);
                return square;
            });

        int total = pipeline.reduce(0, Integer::sum);   // terminal op drives the stream

        System.out.println("sum of squares = " + total
            + "   (took " + (System.currentTimeMillis() - start) + " ms)");
        System.out.println("Raise DefaultAction(...) to run slower; lower it to run faster.");
    }
}
