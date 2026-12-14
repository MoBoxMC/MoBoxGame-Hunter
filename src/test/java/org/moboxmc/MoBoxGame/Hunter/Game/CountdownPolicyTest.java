package org.moboxmc.MoBoxGame.Hunter.Game;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CountdownPolicyTest {
    @Test
    public void seventyFivePercentOfSixteenIsTwelve() {
        assertEquals(12,CountdownPolicy.thresholdPlayers(16,75));
    }

    @Test
    public void shortensOnlyAboveThresholdAndAboveTarget() {
        assertTrue(CountdownPolicy.shouldShorten(30,12,16,75,15));
        assertFalse(CountdownPolicy.shouldShorten(30,11,16,75,15));
        assertFalse(CountdownPolicy.shouldShorten(15,16,16,75,15));
    }
}