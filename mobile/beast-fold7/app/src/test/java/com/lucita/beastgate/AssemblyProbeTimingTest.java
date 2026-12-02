package com.lucita.beastgate;

import org.junit.Test;
import static org.junit.Assert.*;

public class AssemblyProbeTimingTest {
    @Test public void slowConsecutiveDetectionsAdvanceEveryTargetOnlyAfterDrawnGreen() {
        AssemblyProbe gate = new AssemblyProbe(0, 4);
        long start = 0;
        for (int target = 0; target < 4; target++) {
            assertEquals(target, gate.target());
            assertEquals(0, gate.holdMs());
            gate.observe(start, start + 100, true, true);
            gate.observe(start + 400, start + 500, true, true);
            assertEquals(400, gate.holdMs());
            gate.observe(start + 965, start + 1065, true, true);
            assertEquals(800, gate.holdMs());
            gate.observe(start + 4964, start + 5064, true, true);
            assertEquals(AssemblyProbe.Phase.WORKING, gate.phase());
            gate.observe(start + 4965, start + 5065, true, true);
            assertEquals(AssemblyProbe.Phase.RELEASE, gate.phase());
            assertFalse(gate.tick(start + 9000));
            gate.acknowledgeGreen(target, start + 9000);
            assertFalse(gate.tick(start + 11999));
            assertTrue(gate.tick(start + 12000));
            start += 12000;
        }
        assertTrue(gate.finished());
    }

    @Test public void sixHundredMillisecondBoundaryCountsButLongerGapsReset() {
        AssemblyProbe gate = new AssemblyProbe(0);
        gate.observe(0, 0, true, true);
        gate.observe(600, 600, true, true);
        assertEquals(600, gate.holdMs());
        gate.observe(1201, 1201, true, true);
        assertEquals(0, gate.holdMs());
        gate.observe(1802, 1802, true, true);
        assertEquals(0, gate.holdMs());
        assertEquals(AssemblyProbe.Phase.WORKING, gate.phase());
        gate.acknowledgeGreen(0, 10000);
        assertFalse(gate.tick(20000));
    }

    @Test public void invalidObservationsDoNotBridgeSlowDetectionIntervals() {
        AssemblyProbe gate = new AssemblyProbe(0);
        gate.observe(0, 0, true, true);
        gate.observe(400, 400, true, true);
        gate.observe(600, 600, false, true);
        gate.observe(800, 800, true, true);
        assertEquals(400, gate.holdMs());
        gate.observe(1000, 1000, false, true);
        gate.observe(1200, 1200, true, true);
        assertEquals(400, gate.holdMs());
        gate.acknowledgeGreen(0, 10000);
        assertFalse(gate.tick(20000));
    }

    @Test public void staleResultAndLongOutageCannotSupplyHoldTime() {
        AssemblyProbe gate = new AssemblyProbe(0);
        gate.observe(0, 0, true, true);
        gate.observe(400, 400, true, true);
        gate.observe(600, 1401, true, true);
        gate.observe(1500, 1500, true, true);
        assertEquals(0, gate.holdMs());
        gate.observe(1900, 1900, true, true);
        assertEquals(400, gate.holdMs());
    }

    @Test public void duplicateFramesAndWrongTargetDoNotSupplyHoldTime() {
        AssemblyProbe gate = new AssemblyProbe(0);
        gate.observe(0, 0, true, true);
        gate.observe(400, 400, true, true);
        gate.observe(400, 500, true, true);
        gate.observe(300, 600, true, true);
        assertEquals(400, gate.holdMs());
        gate.observe(800, 800, true, false);
        assertEquals(0, gate.holdMs());
        assertEquals(AssemblyProbe.Phase.APPROACH, gate.phase());
    }
}
