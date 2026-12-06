package org.moboxmc.MoBoxGame.Hunter.model;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LocationSpecTest {
    @Test
    public void parsesSixFields() {
        LocationSpec spec = LocationSpec.parse("world,1.5,64,2.5,90,-10");
        assertEquals("world",spec.getWorldName());
        assertEquals(1.5D,spec.getX(),0.0001D);
        assertEquals(64.0D,spec.getY(),0.0001D);
        assertEquals(2.5D,spec.getZ(),0.0001D);
        assertEquals(90.0F,spec.getYaw(),0.0001F);
        assertEquals(-10.0F,spec.getPitch(),0.0001F);
    }

    @Test
    public void parsesFourFieldsWithDefaultRotation() {
        LocationSpec spec = LocationSpec.parse("world_nether,-8,70,12");
        assertEquals(0.0F,spec.getYaw(),0.0001F);
        assertEquals(0.0F,spec.getPitch(),0.0001F);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsWrongFieldCount() {
        LocationSpec.parse("world,1,2");
    }
}