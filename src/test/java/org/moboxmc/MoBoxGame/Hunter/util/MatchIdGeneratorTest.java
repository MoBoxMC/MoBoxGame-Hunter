package org.moboxmc.MoBoxGame.Hunter.util;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class MatchIdGeneratorTest {
    @Test
    public void generatesEightUppercaseBase36Characters() {
        for (int i = 0; i < 100; i++) {
            String id = MatchIdGenerator.generate(new Random(i));
            assertEquals(8,id.length());
            assertEquals(id.toUpperCase(java.util.Locale.ROOT),id);
            assertTrue(MatchIdGenerator.isValid(id));
        }
    }

    @Test
    public void validatesShape() {
        assertTrue(MatchIdGenerator.isValid("A1B2C3D4"));
        assertFalse(MatchIdGenerator.isValid("A1B2C3D"));
        assertFalse(MatchIdGenerator.isValid("A1B2C3D-"));
    }

    @Test
    public void differentIdAvoidsPrevious() {
        String previous = "AAAAAAAA";
        String next = MatchIdGenerator.generateDifferent(previous);
        assertEquals(8,next.length());
        assertNotEquals(previous,next);
    }
}