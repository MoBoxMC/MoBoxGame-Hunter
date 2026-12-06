package org.moboxmc.MoBoxGame.Hunter.service;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Model.GameState;
import org.moboxmc.MoBoxGame.Lib.Model.MotdStatus;
import org.moboxmc.MoBoxGame.Lib.Model.ServerType;
import org.moboxmc.MoBoxGame.Lib.Motd.DefaultMotdCodec;

import static org.junit.Assert.assertTrue;

public class MotdMatchIdTest {
    @Test
    public void encodesOptionalMatchIdAsTenthField() {
        MotdStatus status = new MotdStatus();
        status.setServerType(ServerType.GAME);
        status.setGameId("hunter");
        status.setRoomId("01");
        status.setState(GameState.WAITING);
        status.setOnline(3);
        status.setReserved(0);
        status.setMax(8);
        status.setMapId("map01");
        status.setMatchId("ABCD1234");
        String line = new DefaultMotdCodec().encode(status);
        assertTrue(line,line.endsWith("|ABCD1234"));
    }
}