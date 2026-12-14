package org.moboxmc.MoBoxGame.Hunter.Game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 按配置比例分配猎人与逃亡者，并尽量尊重等待阶段角色偏好。
 */
public final class RoleDistributor {
    private RoleDistributor() {
    }

    public static int runnerCount(int playerCount,int runnerParts,int hunterParts) {
        if (playerCount < 2) {
            throw new IllegalArgumentException("玩家数至少为 2");
        }
        if (runnerParts <= 0 || hunterParts <= 0) {
            throw new IllegalArgumentException("角色比例必须大于 0");
        }
        int count = (int) Math.round(playerCount * (double) runnerParts / (runnerParts + hunterParts));
        if (count < 1) {
            count = 1;
        }
        if (count > playerCount - 1) {
            count = playerCount - 1;
        }
        return count;
    }

    public static Assignment distribute(int playerCount,int runnerParts,int hunterParts,Random random) {
        List<RolePreference> preferences = new ArrayList<RolePreference>(playerCount);
        for (int i = 0; i < playerCount; i++) {
            preferences.add(RolePreference.NONE);
        }
        return distributeWithPreferences(preferences,runnerParts,hunterParts,random);
    }

    public static Assignment distributeWithPreferences(List<RolePreference> preferences,int runnerParts,int hunterParts,
                                                        Random random) {
        return distributeWithPreferences(preferences,Collections.<Integer>emptySet(),runnerParts,hunterParts,random);
    }

    public static Assignment distributeWithPreferences(List<RolePreference> preferences,Set<Integer> priorityIndexes,
                                                        int runnerParts,int hunterParts,Random random) {
        if (preferences == null || preferences.size() < 2) {
            throw new IllegalArgumentException("玩家数至少为 2");
        }
        int playerCount = preferences.size();
        int runnerQuota = runnerCount(playerCount,runnerParts,hunterParts);
        Random source = random == null ? new Random() : random;
        List<Integer> priorityRunners = new ArrayList<Integer>();
        List<Integer> normalRunners = new ArrayList<Integer>();
        List<Integer> normalHunters = new ArrayList<Integer>();
        List<Integer> priorityHunters = new ArrayList<Integer>();
        List<Integer> none = new ArrayList<Integer>();
        for (int i = 0; i < playerCount; i++) {
            Integer index = Integer.valueOf(i);
            RolePreference preference = preferences.get(i);
            boolean priority = priorityIndexes != null && priorityIndexes.contains(index);
            if (preference == RolePreference.RUNNER) {
                if (priority) {
                    priorityRunners.add(index);
                } else {
                    normalRunners.add(index);
                }
            } else if (preference == RolePreference.HUNTER) {
                if (priority) {
                    priorityHunters.add(index);
                } else {
                    normalHunters.add(index);
                }
            } else {
                none.add(index);
            }
        }
        Collections.shuffle(priorityRunners,source);
        Collections.shuffle(normalRunners,source);
        Collections.shuffle(none,source);
        Collections.shuffle(normalHunters,source);
        Collections.shuffle(priorityHunters,source);
        Set<Integer> runners = new HashSet<Integer>();
        //优先玩家的期望先兑现；NONE 不进入优先层；最后才强制补齐 VIP 的相反偏好。
        fill(runners,priorityRunners,runnerQuota);
        fill(runners,normalRunners,runnerQuota);
        fill(runners,none,runnerQuota);
        fill(runners,normalHunters,runnerQuota);
        fill(runners,priorityHunters,runnerQuota);
        List<Integer> runnerIndexes = new ArrayList<Integer>(runners);
        List<Integer> hunterIndexes = new ArrayList<Integer>();
        List<Integer> unsatisfied = new ArrayList<Integer>();
        for (int i = 0; i < playerCount; i++) {
            Integer index = Integer.valueOf(i);
            RolePreference preference = preferences.get(i);
            if (runners.contains(index)) {
                if (preference == RolePreference.HUNTER) {
                    unsatisfied.add(index);
                }
            } else {
                hunterIndexes.add(index);
                if (preference == RolePreference.RUNNER) {
                    unsatisfied.add(index);
                }
            }
        }
        Collections.sort(runnerIndexes);
        Collections.sort(hunterIndexes);
        Collections.sort(unsatisfied);
        return new Assignment(runnerIndexes,hunterIndexes,unsatisfied);
    }
    private static void fill(Set<Integer> selected,List<Integer> source,int quota) {
        for (int i = 0; i < source.size() && selected.size() < quota; i++) {
            selected.add(source.get(i));
        }
    }

    public static final class Assignment {
        private final List<Integer> runnerIndexes;
        private final List<Integer> hunterIndexes;
        private final List<Integer> unsatisfiedPreferences;

        private Assignment(List<Integer> runnerIndexes,List<Integer> hunterIndexes,List<Integer> unsatisfiedPreferences) {
            this.runnerIndexes = Collections.unmodifiableList(new ArrayList<Integer>(runnerIndexes));
            this.hunterIndexes = Collections.unmodifiableList(new ArrayList<Integer>(hunterIndexes));
            this.unsatisfiedPreferences = Collections.unmodifiableList(new ArrayList<Integer>(unsatisfiedPreferences));
        }

        public List<Integer> getRunnerIndexes() {
            return runnerIndexes;
        }

        public List<Integer> getHunterIndexes() {
            return hunterIndexes;
        }

        public List<Integer> getUnsatisfiedPreferences() {
            return unsatisfiedPreferences;
        }

        public boolean hasUnsatisfiedPreferences() {
            return !unsatisfiedPreferences.isEmpty();
        }
    }
}