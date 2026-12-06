package org.moboxmc.MoBoxGame.Hunter.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * 按配置比例分配猎人与逃亡者，并保证双方至少各一人。
 */
public final class RoleDistributor {
    private RoleDistributor() {
    }

    public static Assignment distribute(int playerCount, int runnerParts, int hunterParts, Random random) {
        if (playerCount < 2) {
            throw new IllegalArgumentException("玩家数至少为 2");
        }
        if (runnerParts <= 0 || hunterParts <= 0) {
            throw new IllegalArgumentException("角色比例必须大于 0");
        }
        int runnerCount = (int) Math.round(playerCount * (double) runnerParts / (runnerParts + hunterParts));
        if (runnerCount < 1) {
            runnerCount = 1;
        }
        if (runnerCount > playerCount - 1) {
            runnerCount = playerCount - 1;
        }
        List<Integer> indexes = new ArrayList<Integer>(playerCount);
        for (int i = 0; i < playerCount; i++) {
            indexes.add(Integer.valueOf(i));
        }
        Collections.shuffle(indexes,random == null ? new Random() : random);
        List<Integer> runners = new ArrayList<Integer>(indexes.subList(0,runnerCount));
        List<Integer> hunters = new ArrayList<Integer>(indexes.subList(runnerCount,playerCount));
        Collections.sort(runners);
        Collections.sort(hunters);
        return new Assignment(runners,hunters);
    }

    public static final class Assignment {
        private final List<Integer> runnerIndexes;
        private final List<Integer> hunterIndexes;

        private Assignment(List<Integer> runnerIndexes, List<Integer> hunterIndexes) {
            this.runnerIndexes = Collections.unmodifiableList(new ArrayList<Integer>(runnerIndexes));
            this.hunterIndexes = Collections.unmodifiableList(new ArrayList<Integer>(hunterIndexes));
        }

        public List<Integer> getRunnerIndexes() {
            return runnerIndexes;
        }

        public List<Integer> getHunterIndexes() {
            return hunterIndexes;
        }
    }
}