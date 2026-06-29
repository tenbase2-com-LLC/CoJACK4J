package cojack4j.examples;

import cojack4j.CoJack4J;
import cojack4j.Gui;

import java.awt.GraphicsEnvironment;
import java.util.stream.Stream;

/**
 * Opens the CoJACK runtime GUIs as a stream option. On a desktop this pops the trace, datalog,
 * probing and activation‑monitor windows; under a headless JVM it reports that and exits cleanly.
 *
 * <pre>
 *   java -cp "build/classes;.;%COJACK_LIBS%" cojack4j.examples.GuiDemo
 * </pre>
 */
public class GuiDemo {

    public static void main(String[] args) {
        CoJack4J.init("data/cojack.xml");      // load cognitive config first

        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Headless JVM - GUIs not shown. On a desktop this would open: "
                + java.util.Arrays.toString(Gui.values()));
            return;
        }

        // The stream option: each Gui choice flows through and opens its window.
        Stream.of(Gui.TRACE, Gui.DATALOG, Gui.PROBE, Gui.ACTIVATION)
              .forEach(CoJack4J::show);

        System.out.println("Opened: TRACE, DATALOG, PROBE, ACTIVATION. Close the windows to exit.");
    }
}
