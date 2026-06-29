package cojack4j.examples;

import aos.jack.jak.agent.Agent;
import cojack4j.CoJack4J;
import cojack4j.Cog;
import cojack4j.CognitiveProfile;

import java.util.List;
import java.util.stream.LongStream;

import static cojack4j.CognitiveParameters.*;
import static java.util.stream.Stream.of;

/**
 * Illustrates the stream‑like cognitive‑parameter API. Not a runnable {@code main} on its own —
 * it assumes CoJACK is initialised and {@code agent}/{@code squad} are live cognitive agents.
 *
 * <p>Shown for review of the call shapes; see the design doc for semantics.
 */
public class CognitiveDemo {

    void configureBaseline(Agent agent) {
        // The reference sketch, expressed as a real Stream + terminal Collector:
        of( DefaultAction(2.0),
            Activation(0.85),
            Decay(0.12),
            Threshold(0.6),
            Latency(150),
            Noise(0.05) )
          .collect(CoJack4J.into(agent));     // ApplyMode.BASE @ tick 0
    }

    void applyProfileAcrossSquad(List<Agent> squad) {
        CognitiveProfile fatigued = of( Decay(0.90), Noise(0.05), Latency(220) )
                                      .collect(CoJack4J.toProfile());
        squad.stream().forEach(fatigued);     // CognitiveProfile is a Consumer<Agent>
    }

    void perTypeOverride(Agent agent) {
        of( Cog.PLAN_VALUE.of("EngagePlan").set(5.0),
            Cog.DEFAULT_ACTION_TIME.of("Belief").set(0.02) )
          .collect(CoJack4J.into(agent));
    }

    void midRunOverride(Agent agent, long now) {
        of( Threshold(0.8), Noise(0.12) )
          .collect(CoJack4J.override(agent, now));   // setValueAt + lock
    }

    double averageDecayOverWindow(Agent agent) {
        return CoJack4J.sample(agent, Cog.DECAY_RATE, LongStream.rangeClosed(0, 1000))
                       .average().orElseThrow();
    }
}
