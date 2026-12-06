package org.moboxmc.MoBoxGame.Hunter.game;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ReconnectPolicyTest {
    @Test
    public void restoresWithinGraceAndSameMatch() {
        assertTrue(ReconnectPolicy.canRestore(PlayerStatus.RECONNECTING,false,
                "ABCDEFGH","ABCDEFGH","ABCDEFGH",true,1000L,5000L,10L));
    }

    @Test
    public void rejectsVoluntaryLeaveAndExpiredGrace() {
        assertFalse(ReconnectPolicy.canRestore(PlayerStatus.RECONNECTING,true,
                "ABCDEFGH","ABCDEFGH",null,true,1000L,5000L,10L));
        assertFalse(ReconnectPolicy.canRestore(PlayerStatus.RECONNECTING,false,
                "ABCDEFGH","ABCDEFGH",null,true,1000L,12001L,10L));
    }

    @Test
    public void proxyMatchIsOptionalWhenNotRequired() {
        assertTrue(ReconnectPolicy.canRestore(PlayerStatus.RECONNECTING,false,
                "ABCDEFGH","ABCDEFGH",null,false,1000L,2000L,10L));
    }

    @Test
    public void rejectsStaleServerOrProxyMatch() {
        assertFalse(ReconnectPolicy.canRestore(PlayerStatus.RECONNECTING,false,
                "ABCDEFGH","IJKLMNOP",null,true,1000L,2000L,10L));
        assertFalse(ReconnectPolicy.canRestore(PlayerStatus.RECONNECTING,false,
                "ABCDEFGH","ABCDEFGH","IJKLMNOP",true,1000L,2000L,10L));
    }
}