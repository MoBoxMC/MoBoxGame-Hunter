package org.moboxmc.MoBoxGame.Hunter.Service;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Hunter.Config.HunterConfig;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerRole;
import org.moboxmc.MoBoxGame.Hunter.Game.PlayerStatus;
import org.moboxmc.MoBoxGame.Hunter.Game.WinResult;
import org.moboxmc.MoBoxGame.Hunter.Integration.LevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.NoopLevelScoreHook;
import org.moboxmc.MoBoxGame.Hunter.Integration.VipBonusHook;
import org.moboxmc.MoBoxGame.Hunter.Model.GamePlayer;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;
import org.moboxmc.MoBoxGame.Lib.Platform.LibLogger;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import static org.junit.Assert.assertEquals;

public class ScoreServiceTest {
    @Test
    public void appliesKillsWinBonusesAndVipMultiplier() throws Exception {
        HunterConfig config = new HunterConfig(new YamlConfig(
                new File("src/main/resources/moboxgame/hunter/config.yml").toPath(),
                new Yaml(new SafeConstructor())));
        List<GamePlayer> players = new ArrayList<GamePlayer>();
        UUID hunterId = UUID.randomUUID();
        UUID runnerId = UUID.randomUUID();
        GamePlayer hunter = new GamePlayer(hunterId,"Hunter",PlayerRole.HUNTER,PlayerStatus.ALIVE,null,null);
        hunter.addKill();
        hunter.addKill();
        GamePlayer runner = new GamePlayer(runnerId,"Runner",PlayerRole.RUNNER,PlayerStatus.ELIMINATED,null,null);
        runner.addKill();
        players.add(hunter);
        players.add(runner);
        VipBonusHook vip = new VipBonusHook() {
            @Override public boolean isAvailable() { return true; }
            @Override public double multiplier(UUID playerId) { return 1.5D; }
        };
        ScoreService service = new ScoreService(new NoopLevelScoreHook(),vip,new SilentLogger());
        List<ScoreEntry> scores = service.calculate(players,WinResult.HUNTERS,config);
        assertEquals(2,scores.size());
        long hunterScore = scores.get(0).getPlayerId().equals(hunterId) ? scores.get(0).getFinalScore() : scores.get(1).getFinalScore();
        long runnerScore = scores.get(0).getPlayerId().equals(runnerId) ? scores.get(0).getFinalScore() : scores.get(1).getFinalScore();
        assertEquals(38L,hunterScore);
        assertEquals(12L,runnerScore);
    }

    private static final class SilentLogger implements LibLogger {
        private boolean debug;
        @Override public void info(String message) { }
        @Override public void warn(String message) { }
        @Override public void error(String message) { }
        @Override public void error(String message,Throwable throwable) { }
        @Override public void debug(String message) { }
        @Override public boolean isDebug() { return debug; }
        @Override public void setDebug(boolean debug) { this.debug = debug; }
    }
}