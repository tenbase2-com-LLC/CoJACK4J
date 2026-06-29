package cojack4j;

/**
 * The CoJACK runtime graphical interfaces (User Guide §10), openable as a "stream option" via
 * {@link CoJack4J#show(Gui...)}:
 *
 * <pre>{@code
 *   CoJack4J.init("data/cojack.xml");
 *   java.util.stream.Stream.of(Gui.TRACE, Gui.DATALOG, Gui.PROBE, Gui.ACTIVATION)
 *                          .forEach(CoJack4J::show);
 * }</pre>
 *
 * <p>These are Swing windows: they need a display (not headless) and CoJACK to be initialised first.
 */
public enum Gui {
    /** Detailed execution trace window (§10.2) — forces {@code aos.cojack.tracer.traceOnGUI}. */
    TRACE,
    /** Statistical data‑logging window (§10.3) — forces {@code aos.cojack.datalog.traceOnGUI}. */
    DATALOG,
    /** On‑line cognitive‑parameter & moderator probing/modification window (§10.4). */
    PROBE,
    /** Activation‑levels monitor for beliefs/plans/intentions (§10.5). */
    ACTIVATION
}
