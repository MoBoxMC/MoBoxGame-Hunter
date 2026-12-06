package org.moboxmc.MoBoxGame.Hunter.Network;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Protocol.GsonPayloadCodec;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerConnectPayload;
import org.moboxmc.MoBoxGame.Lib.Protocol.Payload.PlayerLeaveGamePayload;

import java.util.Map;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class GamePayloadTest {
    private final GsonPayloadCodec codec = new GsonPayloadCodec();

    @Test
    public void typedPlayerConnectKeepsMatchAndReconnect() throws Exception {
        UUID playerId = UUID.randomUUID();
        PlayerConnectPayload source = new PlayerConnectPayload();
        source.setPlayerUuid(playerId);
        source.setGameId("hunter");
        source.setRoomId("01");
        source.setServerId("hunter-01");
        source.setMatchId("ABCD1234");
        source.setReconnect(true);
        Map<String,Object> map = codec.encode(source);
        PlayerConnectPayload decoded = codec.decode(map,PlayerConnectPayload.class);
        assertEquals(playerId,decoded.getPlayerUuid());
        assertEquals("ABCD1234",decoded.getMatchId());
        assertTrue(decoded.isReconnect());
    }

    @Test
    public void typedPlayerLeaveKeepsMatchAndReason() throws Exception {
        UUID playerId = UUID.randomUUID();
        PlayerLeaveGamePayload source = new PlayerLeaveGamePayload();
        source.setPlayerUuid(playerId);
        source.setGameId("hunter");
        source.setRoomId("01");
        source.setMatchId("ABCD1234");
        source.setReason("lobby");
        source.setLeaveAt(123456789L);
        Map<String,Object> map = codec.encode(source);
        PlayerLeaveGamePayload decoded = codec.decode(map,PlayerLeaveGamePayload.class);
        assertEquals(playerId,decoded.getPlayerUuid());
        assertEquals("ABCD1234",decoded.getMatchId());
        assertEquals("lobby",decoded.getReason());
        assertEquals(123456789L,decoded.getLeaveAt());
    }
}