package org.moboxmc.MoBoxGame.Hunter.Menu;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Menu.API.MenuProvider;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MenuProviderContractTest {
    @Test
    public void providersExposeUniqueMenuIdsAndValidSizes() {
        MenuProvider[] providers = new MenuProvider[] {
                new HunterMainMenuProvider(null,null,null),
                new HunterPreferenceMenuProvider(null,null,null),
                new HunterTeamMenuProvider(null,null,null),
                new HunterSpectatorMenuProvider(null,null,null),
                new HunterAdminMenuProvider(null,null,null)
        };
        Set<String> ids = new HashSet<String>();
        for (MenuProvider provider : providers) {
            assertTrue(ids.add(provider.getMenuId()));
            assertTrue(provider.getSize() >= 9);
            assertEquals(0,provider.getSize() % 9);
        }
        assertTrue(ids.contains(HunterMenuIds.MAIN));
        assertTrue(ids.contains(HunterMenuIds.PREFERENCE));
        assertTrue(ids.contains(HunterMenuIds.TEAM));
        assertTrue(ids.contains(HunterMenuIds.SPECTATOR));
        assertTrue(ids.contains(HunterMenuIds.ADMIN));
    }

    @Test
    public void adminAndPreferencePermissionsAreExplicit() {
        MenuProvider admin = new HunterAdminMenuProvider(null,null,null);
        MenuProvider preference = new HunterPreferenceMenuProvider(null,null,null);
        assertEquals(HunterAdminMenuProvider.PERMISSION,admin.getPermission());
        assertEquals("moboxgame.hunter.play",preference.getPermission());
        assertNull(new HunterMainMenuProvider(null,null,null).getPermission());
    }

    @Test
    public void noopGatewayNeverClaimsMenuOrItemAvailability() {
        NoopHunterMenuGateway gateway = new NoopHunterMenuGateway(null,null);
        gateway.initialize();
        assertFalse(gateway.isAvailable());
        assertFalse(gateway.isWaitingItem(null));
        assertFalse(gateway.openMain(null));
        gateway.shutdown();
    }
}
