package cojack4j.examples;

import cojack4j.Cog;
import cojack4j.Cognition;
import cojack4j.CognitiveProfile;

import java.util.ArrayList;
import java.util.List;

import static cojack4j.CognitiveParameters.*;

/**
 * Errors of commission — recalling the wrong (but similar) thing.
 *
 * <p>{@code recall(activationFn, similarityFn)} runs the normal threshold/ordering pass, then each
 * retained item may be replaced by its most similar neighbour. The chance of confusion rises with
 * similarity above {@code MISMATCH_SIMILARITY} and falls as {@code MISMATCH_PENALTY} increases;
 * {@code ERROR_OF_COMMISSION_SEED} makes it reproducible.
 */
public class ErrorsOfCommission {

    record Word(String text, double activation, double feature) {}

    // pairs with near-identical features are easily confused: cat/bat, dog/log
    static final List<Word> WORDS = List.of(
        new Word("cat",  0.9, 10.0),
        new Word("bat",  0.8, 10.4),
        new Word("dog",  0.9, 50.0),
        new Word("log",  0.8, 50.6),
        new Word("fish", 0.9, 95.0));

    public static void main(String[] args) {
        System.out.println("Errors of commission (similarity confusion)\n");
        System.out.println("words: " + WORDS.stream().map(Word::text).toList() + "\n");

        var similarity = Cognition.<Word>numericSimilarity(Word::feature);

        // loose memory (low penalty) confuses a lot; disciplined memory (high penalty) rarely does.
        run("loose memory  (MISMATCH_PENALTY 0.0)", 0.0, similarity);
        run("strict memory (MISMATCH_PENALTY 6.0)", 6.0, similarity);

        System.out.println("Higher MISMATCH_PENALTY => fewer confusions.");
    }

    private static void run(String label, double penalty,
                            java.util.function.ToDoubleBiFunction<Word, Word> similarity) {
        Cognition cog = Cognition.of(CognitiveProfile.of(
            param(Cog.ACTIVATION_THRESHOLD, 0.0),       // keep everything; isolate commission
            param(Cog.MISMATCH_SIMILARITY, 0.0),        // confusion possible above this floor
            param(Cog.MISMATCH_PENALTY, penalty),
            seed(Cog.ERROR_OF_COMMISSION_SEED, 42L)));  // reproducible

        List<Word> clean    = WORDS.stream().collect(cog.recall(Word::activation));
        List<Word> recalled = WORDS.stream().collect(cog.recall(Word::activation, similarity));

        System.out.println(label);
        System.out.println("  recalled : " + recalled.stream().map(Word::text).toList());
        List<String> swaps = new ArrayList<>();
        for (int i = 0; i < clean.size(); i++) {
            if (clean.get(i) != recalled.get(i)) {
                swaps.add(clean.get(i).text() + "->" + recalled.get(i).text());
            }
        }
        System.out.println("  confused : " + (swaps.isEmpty() ? "(none)" : swaps)
            + "  <- errors of commission");
        System.out.println();
    }
}
