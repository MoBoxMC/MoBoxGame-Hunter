package org.moboxmc.MoBoxGame.Hunter.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class TimeUtilTest {
    @Test
    public void calculatesCeilingSeconds() {
        assertEquals(1,TimeUtil.secondsLeft(1001L,1000L));
        assertEquals(0,TimeUtil.secondsLeft(1000L,1000L));
        assertEquals(0,TimeUtil.secondsLeft(1L,1000L));
    }

    @Test
    public void formatsMatchTimestamp() {
        String value = TimeUtil.matchTimestamp(0L);
        assertEquals(15,value.length());
        assertTrue(value.indexOf('-') > 0);
    }
}