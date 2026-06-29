# CoJACK4J

**Stream-like cognitive parameters for plain Java apps.**

CoJACK4J exposes the full set of [CoJACK](https://en.wikipedia.org/wiki/JACK_Intelligent_Agents) cognitive
parameters and applies CoJACK's cognitive *effects* — pacing, retrieval thresholds, memory confusion,
utility choice — to ordinary `java.util.stream` pipelines. No JACK kernel, no agent, no CatMan: it runs
in a plain old Java `main()`.

```java
import static cojack4j.CognitiveParameters.*;

Cognition cog = Cognition.of(CognitiveProfile.of(DefaultAction(0.30)));

numbers.stream()
       .map(cog.pace())                 // a cognitive delay per element
       .map(n -> process(n))            // your ordinary code
       .reduce(0, Integer::sum);
```

---

## Why

CoJACK is a cognitive architecture (an extension of JACK Intelligent Agents) that makes simulated humans
behave realistically: cognition takes time, memory retrieval can fail or fetch the wrong thing, attention
is limited. CoJACK4J takes those *parameters and effects* and makes them usable on plain Java streams, so
you can give everyday code cognitively-plausible timing and error behaviour without modelling a full BDI
agent.

## Requirements

- **Java 21+**
- **AOS CoJACK 1.1.3** (provides `cojack.jar` + `jack.jar`). CoJACK is a proprietary AOS product — you must
  supply your own install. CoJACK4J compiles and runs against it but does not redistribute it.

> The build scripts point at a default install path
> (`C:\Program Files (x86)\AOS\CoJACK.1.1.3-b100\lib`). Edit `build-cojack4j.bat` / `run-cojack4j.bat`
> if yours differs.

## Quick start

```bat
git clone <your-repo-url> CoJACK4J
cd CoJACK4J
run-cojack4j.bat            :: builds if needed, then runs the QuickStart example
```

Expected output:

```
CoJACK4J QuickStart

Paced 5 items at 0.10s each -> 540 ms
Same stream at speed(4x)     -> 130 ms

Recalled (threshold 0.5): [alpha, echo, charlie]
(faint items below 0.5 were dropped - errors of omission)
```

Run any bundled example by name:

```bat
run-cojack4j.bat PacedWork             :: a stream that runs code, paced by DEFAULT_ACTION_TIME
run-cojack4j.bat ErrorsOfOmission      :: ACTIVATION_THRESHOLD drops low-activation items
run-cojack4j.bat ErrorsOfCommission    :: similarity confuses items for similar neighbours
run-cojack4j.bat SentryApp             :: fuller sample: perceive / recall / confuse / decide
run-cojack4j.bat CognitiveStreamDemo   :: pace + recall + commission + real-engine bridge
run-cojack4j.bat GuiDemo               :: opens the trace / datalog / probe / activation GUIs
```

### Errors of omission and commission

Two minimal apps isolate the two classic memory errors:

```
ErrorsOfOmission           ErrorsOfCommission
  threshold 0.40             loose memory (MISMATCH_PENALTY 0.0)
    recalled: keys,phone,      recalled: log, log, bat, cat, dog
              wallet           confused: cat->bat, dog->log, ...
    omitted : umbrella,      strict memory (MISMATCH_PENALTY 6.0)
              passport         confused: (none)
```

`recall(activationFn)` drops items below `ACTIVATION_THRESHOLD` (omission); adding a similarity function,
`recall(activationFn, similarityFn)`, lets retained items be swapped for similar neighbours (commission).

---

## Core concepts

### 1. `CognitiveProfile` — the parameter "head"

An ordered, keyed, mergeable set of parameter settings. Build it from the friendly factories (or any of
the parameters via `param(...)`), reuse it, save/load it as a preset.

```java
CognitiveProfile alert    = CognitiveProfile.of(DefaultAction(0.04), Decay(0.12),
                                                param(Cog.ACTIVATION_THRESHOLD, 0.35));
CognitiveProfile fatigued = alert.merge(CognitiveProfile.of(DefaultAction(0.12),
                                                param(Cog.ACTIVATION_THRESHOLD, 0.60)));
alert.save(Path.of("alert.properties"));           // presets / parameter sweeps
```

### 2. `Cognition` — the stream operators

Wrap a profile in a `Cognition` and apply effects to ordinary streams. Activation/gain are always
**caller-supplied** (`ToDoubleFunction`) — CoJACK4J supplies the machinery on top, and computes no
base-level activation (no ACT-R).

| Effect | Parameters | API |
|---|---|---|
| **Pace / speed** | `DEFAULT_ACTION_TIME` | `cog.pace(stream)`, `cog.pace()`, `cog.act(Runnable)`, `cog.speed(x)` |
| **Retrieval latency** | `LATENCY_FACTOR`, `LATENCY_EXPONENT` | `cog.latency(stream, activationFn)` |
| **Recall / select** (omission) | `ACTIVATION_THRESHOLD`, `ACTIVATION_NOISE`, … | `stream.collect(cog.recall(activationFn))`, `cog.select(activationFn)` |
| **Commission errors** | `MISMATCH_SIMILARITY`, `MISMATCH_PENALTY`, … | `stream.collect(cog.recall(activationFn, similarityFn))` |
| **Utility choice** | `EVENT_SIGNIFICANCE`, `PLAN_VALUE`, … | `stream.collect(cog.prioritize(gainFn))`, `cog.choose(gainFn)` |

`Cognition.roles()` returns a `Map<Cog, String>` documenting how every parameter is used. Of the 32
catalog entries, 19 drive a stream operator; the rest (the base/source-activation family and string
config refs) are settable + readable and flow to the real CoJACK engine when applied to an agent.

### All cognitive parameters

Every parameter is **settable** (in a `CognitiveProfile`, applied to an agent or by name) and
**readable** (`cog.value(...)` / `text(...)` / `flag(...)` / `seedOf(...)`). The "Used by" column shows
which stream operator each one drives; "config-only" parameters have no plain-Java stream effect (they
influence CoJACK itself when a profile is applied to a real agent). Generated from `Cog` +
`Cognition.roles()`.

| Parameter | Type | Default | Used by |
|---|---|---|---|
| `DEFAULT_ACTION_TIME` | double | `0.050` | `pace()` / `act()` — run code slower/faster |
| `LATENCY_FACTOR` | double | `0.05` | `latency()` — retrieval delay |
| `LATENCY_EXPONENT` | double | `1.0` | `latency()` — retrieval delay shaping |
| `ACTIVATION_THRESHOLD` | double | `0.0` | `recall()` / `select()` — errors of omission |
| `ACTIVATION_NOISE` | double | `0.001` | `recall()` / `select()` — activation jitter |
| `ACTIVATION_NOISE_SEED` | long | — | `recall()` / `select()` — jitter RNG seed |
| `PERMANENT_ACTIVATION_NOISE` | double | `0.001` | `recall()` / `select()` — activation jitter |
| `MISMATCH_SIMILARITY` | double | `0.0` | `recall(sim)` — commission floor |
| `MISMATCH_PENALTY` | double | `1.0` | `recall(sim)` — fewer confusions as it rises |
| `MAXIMUM_DIFFERENCE` | double | `-1.0` | `recall(sim)` — similarity cap |
| `SIMILAR_BELIEFS_MEMORY` | double | `2.0` | `recall(sim)` — neighbour window |
| `ERROR_OF_COMMISSION_SEED` | long | — | `recall(sim)` — commission RNG seed |
| `EVENT_SIGNIFICANCE` | double | `20` | `prioritize()` / `choose()` — gain weight |
| `PLAN_VALUE` | double | `0` | `prioritize()` / `choose()` — plan value |
| `PLAN_SUCCESS_COST` | double | `10` | `prioritize()` / `choose()` — cost of acting |
| `GOAL_ACTIVATION` | double | `1.0` | `prioritize()` / `choose()` — utility scale |
| `EXPECTED_GAIN_NOISE` | double | `1.0` | `prioritize()` / `choose()` — utility jitter |
| `EXPECTED_GAIN_NOISE_SEED` | long | — | `prioritize()` / `choose()` — utility RNG seed |
| `PLAN_ACTIVATION_NOISE` | double | `0.001` | `prioritize()` / `choose()` — utility jitter |
| `DECAY_RATE` | double | `0.75` | config-only (base activation) |
| `BASE_LEVEL_ACTIVATION` | double | `0.5` | config-only (base activation) |
| `BASE_LEVEL_CONSTANT` | double | `0.01` | config-only (base activation) |
| `BASE_ACTIVATION_FORMULA` | string | — | config-only (base-activation formula) |
| `K_DEPTH` | double | `2.0` | config-only (base activation) |
| `MAXIMUM_ASSOCIATIVE_STRENGTH` | double | `0.0` | config-only (source activation) |
| `EVENT_SOURCE_SCALING_FACTOR` | double | `0.0` | config-only (intention priority) |
| `PERMANENT_ACTIVATION_NOISE_SEED` | long | — | config-only (RNG seed) |
| `PLAN_PERMANENT_ACTIVATION_NOISE` | double | `0.001` | config-only (plan activation) |
| `SIMILARITY_FUNCTION` | string | `aos.cojack.base.NormalSimilarityCalculator` | config-only (class ref) |
| `PARTIAL_MATCHING` | boolean | `false` | config-only (unused in CoJACK 1.1.3) |
| `PLAN_SUCCESS_PROBABILITY` | double | `1.0` | config-only (unused in CoJACK 1.1.3) |
| `RANDOM_SEED` | long | — | config-only (legacy) |

Several parameters also accept an optional **attribute** (a class simple name) for per-type overrides —
e.g. `Cog.PLAN_VALUE.of("EngagePlan").set(5.0)` or `Cog.DEFAULT_ACTION_TIME.of("Belief").set(0.02)`.

### 3. Run code slower or faster

`DEFAULT_ACTION_TIME` is the dial — seconds of "thinking" inserted before each item/block:

```java
cog.act(() -> doWork());          // pause, then run a block
cog.pace(items.stream())...       // pause before each element

Cognition.of(CognitiveProfile.of(DefaultAction(2.0)));   // slow
Cognition.of(CognitiveProfile.of(DefaultAction(0.01)));  // fast
```

---

## Applying parameters to the real CoJACK engine (optional)

The same profiles can be pushed onto a live CoJACK configuration **by agent name**, with no JACK kernel:

```java
CoJack4J.init("data/cojack.xml");                       // load the cognitive config
CognitiveProfile.of(Decay(0.12)).applyTo("sentry-1");   // setBase on the engine
double d = CoJack4J.sample("sentry-1", Cog.DECAY_RATE, LongStream.of(0)).findFirst().orElseThrow();
```

It can also drive a live JACK `Agent` (`profile.applyTo(agent)` / `Stream.of(...).collect(CoJack4J.into(agent))`)
if you do have an agent on hand.

### Plan values and moderator reservoirs

`PLAN_VALUE` (and `PLAN_SUCCESS_COST`, `EVENT_SIGNIFICANCE`, …) drive the `prioritize()`/`choose()`
operator, and accept a per-plan attribute:

```java
CognitiveProfile.of(param(Cog.PLAN_VALUE, 1.5),         // all plans
                    Cog.PLAN_VALUE.of("EngagePlan").set(5.0));   // just EngagePlan
```

A **moderator reservoir** is a level that decays over time per a formula defined in the cognitive config
(e.g. caffeine or fatigue, User Guide §7.7 / §8.8.4). CoJACK4J drives the level and reads the result; the
**decay formula itself is authored in the config / config GUI**, not here:

```java
CoJack4J.init("data/cojack.xml");
if (CoJack4J.isReservoirModerator("sentry-1", "caffeine")) {
    CoJack4J.setReservoir("sentry-1", "caffeine", 1.0, now);     // a shot of caffeine
    double level = CoJack4J.reservoir("sentry-1", "caffeine", now);

    // stream view of the decay formula over the next 60 ticks:
    double[] curve = CoJack4J.sampleReservoir("sentry-1", "caffeine",
                                              LongStream.rangeClosed(now, now + 60)).toArray();
}
```

> The bundled sample config defines no moderators, so `isReservoirModerator(...)` returns `false` there.
> Define a moderator (with its reservoir formula) in your cognitive config to use this — the API binds to
> CoJACK's `Configuration` reservoir methods and is verified to compile/run against `cojack.jar`.

## Runtime GUIs

CoJACK's runtime windows open as a stream option (needs a display):

```java
CoJack4J.init("data/cojack.xml");
Stream.of(Gui.TRACE, Gui.DATALOG, Gui.PROBE, Gui.ACTIVATION).forEach(CoJack4J::show);
```

`PROBE` is the on-line parameter/moderator probing window — handy alongside the by-name `applyTo`/`sample`.

---

## Build

```bat
build-cojack4j.bat        :: -> build\classes\ and build\lib\cojack4j-0.4.0.jar
```

Or manually:

```bat
javac -d build\classes -cp "%COJACK_LIB%\cojack.jar;%COJACK_LIB%\jack.jar" src\cojack4j\*.java
```

The library's entire dependency surface on AOS is three types
(`aos.jack.jak.agent.Agent`, `aos.cojack.configuration.AgentConfiguration` / `Configuration` /
`ValueCalculator`) plus the GUI launchers — all isolated in `CoJackRuntime` / `CoJackGui`.

## Project structure

```
src/cojack4j/
  Cog.java                 the full cognitive-parameter catalog (enum)
  CognitiveParameters.java friendly factories: DefaultAction, Decay, Noise, ... + param(...)
  CognitiveSetting.java    one immutable (parameter, attribute, value) setting
  CognitiveProfile.java    the keyed/ordered "head": merge, stream, save/load, apply
  Cognition.java           the stream operators (pace, latency, recall, commission, choose)
  CoJack4J.java            collectors, by-name apply/sample, init, show(Gui)
  CoJackRuntime.java       the only AOS configuration-engine touch-point
  Gui.java / CoJackGui.java the runtime-GUI stream option
  examples/                QuickStart, PacedWork, ErrorsOfOmission, ErrorsOfCommission,
                           SentryApp, CognitiveStreamDemo, GuiDemo
docs/CoJACK4J-Streams-Design.md   design notes + parameter reference
build-cojack4j.bat / run-cojack4j.bat
```

## Notes & caveats

- **No ACT-R.** CoJACK4J never computes base-level activation from decay/recency. You supply activation;
  it supplies thresholds, ordering, latency, confusion, and utility.
- **Commission errors** use a transparent simplification of CoJACK User Guide §8.6
  (`p = clamp(similarity − MISMATCH_SIMILARITY)`, seeded for reproducibility). CoJACK's own
  partial-matching math is beliefset-bound and not reusable for arbitrary stream elements.
- **Pacing is real wall-clock** (`Thread.sleep`); sub-millisecond action times round to zero.
- **`setBase` is the default apply mode** (reliable in isolation). `setValueAt`/`OVERRIDE` only visibly
  changes a value when a CoJACK moderator is computing it on top of the base.
- **GUIs need a display** and a prior `CoJack4J.init(...)`; under a headless JVM `show(...)` reports cleanly.

## License

The CoJACK4J source in this repository is yours to license as you choose. **AOS CoJACK / JACK
(`cojack.jar`, `jack.jar`) are proprietary AOS products and are not included** — you must obtain them
separately.
