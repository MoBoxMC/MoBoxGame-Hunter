package org.moboxmc.MoBoxGame.Hunter.Game;

import org.junit.Test;

import java.util.HashSet;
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