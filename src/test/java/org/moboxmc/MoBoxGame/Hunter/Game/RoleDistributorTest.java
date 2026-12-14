package org.moboxmc.MoBoxGame.Hunter.Game;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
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
    @Test
    public void vipRunnerPreferenceIsSelectedBeforeNormalRunner() {
        List<RolePreference> preferences = preferences(RolePreference.RUNNER,RolePreference.RUNNER,
                RolePreference.NONE,RolePreference.NONE);
        Set<Integer> priority = new HashSet<Integer>();
        priority.add(Integer.valueOf(1));
        RoleDistributor.Assignment assignment = RoleDistributor.distributeWithPreferences(
                preferences,priority,3,7,new Random(1L));
        assertTrue(assignment.getRunnerIndexes().contains(Integer.valueOf(1)));
        assertFalse(assignment.getRunnerIndexes().contains(Integer.valueOf(0)));
    }

    @Test
    public void vipHunterPreferenceIsNotForcedWhenNormalRunnerCanFillQuota() {
        List<RolePreference> preferences = preferences(RolePreference.HUNTER,RolePreference.RUNNER,
                RolePreference.NONE,RolePreference.NONE);
        Set<Integer> priority = new HashSet<Integer>();
        priority.add(Integer.valueOf(0));
        RoleDistributor.Assignment assignment = RoleDistributor.distributeWithPreferences(
                preferences,priority,3,7,new Random(2L));
        assertFalse(assignment.getRunnerIndexes().contains(Integer.valueOf(0)));
        assertTrue(assignment.getRunnerIndexes().contains(Integer.valueOf(1)));
        assertTrue(assignment.getUnsatisfiedPreferences().isEmpty());
    }

    @Test
    public void priorityOverflowRandomizesWithinPriorityWithoutBreakingQuota() {
        List<RolePreference> preferences = preferences(RolePreference.RUNNER,RolePreference.RUNNER,
                RolePreference.RUNNER,RolePreference.RUNNER);
        Set<Integer> priority = new HashSet<Integer>();
        for (int i = 0; i < 4; i++) {
            priority.add(Integer.valueOf(i));
        }
        Set<Integer> winners = new HashSet<Integer>();
        for (int seed = 0; seed < 30; seed++) {
            RoleDistributor.Assignment assignment = RoleDistributor.distributeWithPreferences(
                    preferences,priority,3,7,new Random(seed));
            assertEquals(1,assignment.getRunnerIndexes().size());
            assertEquals(3,assignment.getUnsatisfiedPreferences().size());
            winners.addAll(assignment.getRunnerIndexes());
        }
        assertTrue(winners.size() > 1);
    }

    @Test
    public void priorityNoneDoesNotConsumePreferencePriority() {
        List<RolePreference> preferences = preferences(RolePreference.NONE,RolePreference.RUNNER,
                RolePreference.NONE,RolePreference.NONE);
        Set<Integer> priority = new HashSet<Integer>();
        priority.add(Integer.valueOf(0));
        RoleDistributor.Assignment assignment = RoleDistributor.distributeWithPreferences(
                preferences,priority,3,7,new Random(4L));
        assertTrue(assignment.getRunnerIndexes().contains(Integer.valueOf(1)));
        assertFalse(assignment.getRunnerIndexes().contains(Integer.valueOf(0)));
    }

    private List<RolePreference> preferences(RolePreference... values) {
        List<RolePreference> result = new ArrayList<RolePreference>();
        for (RolePreference value : values) {
            result.add(value);
        }
        return result;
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