package org.moboxmc.MoBoxGame.Hunter.Game;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RoleDistributorTest {
    @Test
    public void distributesByRatioAndKeepsBothRoles() {
        RoleDistributor.Assignment assignment = RoleDistributor.distribute(4,1,3,new Random(7L));
        assertEquals(1,assignment.getRunnerIndexes().size());
        assertEquals(3,assignment.getHunterIndexes().size());
        HashSet<Integer> all = new HashSet<Integer>();
        all.addAll(assignment.getRunnerIndexes());
        all.addAll(assignment.getHunterIndexes());
        assertEquals(4,all.size());
    }

    @Test
    public void clampsSmallAndLargeGroups() {
        RoleDistributor.Assignment two = RoleDistributor.distribute(2,1,3,new Random(1L));
        assertEquals(1,two.getRunnerIndexes().size());
        assertEquals(1,two.getHunterIndexes().size());
        RoleDistributor.Assignment six = RoleDistributor.distribute(6,1,3,new Random(2L));
        assertEquals(2,six.getRunnerIndexes().size());
        assertEquals(4,six.getHunterIndexes().size());
    }

    @Test
    public void defaultThirtySeventyRatioKeepsBothRolesForThreeToSixteen() {
        for (int count = 3; count <= 16; count++) {
            RoleDistributor.Assignment assignment = RoleDistributor.distribute(count,3,7,new Random(count));
            assertEquals(count,assignment.getRunnerIndexes().size() + assignment.getHunterIndexes().size());
            assertTrue(assignment.getRunnerIndexes().size() >= 1);
            assertTrue(assignment.getHunterIndexes().size() >= 1);
        }
    }

    @Test
    public void honorsPreferencesWhenQuotaAllows() {
        List<RolePreference> preferences = new ArrayList<RolePreference>();
        preferences.add(RolePreference.RUNNER);
        preferences.add(RolePreference.HUNTER);
        preferences.add(RolePreference.HUNTER);
        RoleDistributor.Assignment assignment = RoleDistributor.distributeWithPreferences(preferences,3,7,new Random(5L));
        assertTrue(assignment.getRunnerIndexes().contains(Integer.valueOf(0)));
        assertFalse(assignment.getHunterIndexes().contains(Integer.valueOf(0)));
    }

    @Test
    public void reportsUnsatisfiedPreferencesWhenQuotaIsTighter() {
        List<RolePreference> preferences = new ArrayList<RolePreference>();
        for (int i = 0; i < 4; i++) {
            preferences.add(RolePreference.RUNNER);
        }
        RoleDistributor.Assignment assignment = RoleDistributor.distributeWithPreferences(preferences,3,7,new Random(9L));
        assertEquals(1,assignment.getRunnerIndexes().size());
        assertEquals(3,assignment.getHunterIndexes().size());
        assertEquals(3,assignment.getUnsatisfiedPreferences().size());
    }
    @Test(expected = IllegalArgumentException.class)
    public void rejectsSinglePlayer() {
        RoleDistributor.distribute(1,1,3,new Random(1L));
    }

    @Test
    public void indexesAreDisjoint() {
        RoleDistributor.Assignment assignment = RoleDistributor.distribute(16,1,3,new Random(8L));
        for (Integer runner : assignment.getRunnerIndexes()) {
            assertFalse(assignment.getHunterIndexes().contains(runner));
            assertTrue(runner.intValue() >= 0 && runner.intValue() < 16);
        }
    }
}