package org.moboxmc.MoBoxGame.Hunter.Game;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class TabIdentityResolverTest {
    @Test
    public void waitingAndCountdownNeverExposeFormalRole() {
        assertEquals("WAITING",TabIdentityResolver.resolveRoleId(
                HunterState.WAITING,PlayerRole.RUNNER,PlayerStatus.ALIVE));
        assertEquals("WAITING",TabIdentityResolver.resolveRoleId(
                HunterState.COUNTDOWN,PlayerRole.HUNTER,PlayerStatus.ALIVE));
    }

    @Test
    public void formalRolesAndEliminatedSpectatorAreLive() {
        assertEquals("HUNTER",TabIdentityResolver.resolveRoleId(
                HunterState.RUNNING,PlayerRole.HUNTER,PlayerStatus.ALIVE));
        assertEquals("RUNNER",TabIdentityResolver.resolveRoleId(
                HunterState.RUNNING,PlayerRole.RUNNER,PlayerStatus.RECONNECTING));
        assertEquals("SPECTATOR",TabIdentityResolver.resolveRoleId(
                HunterState.RUNNING,PlayerRole.RUNNER,PlayerStatus.ELIMINATED));
        assertEquals("SPECTATOR",TabIdentityResolver.resolveRoleId(
                HunterState.ENDING,PlayerRole.SPECTATOR,PlayerStatus.ALIVE));
    }
}