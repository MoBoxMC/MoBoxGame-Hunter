package org.moboxmc.MoBoxGame.Hunter.Service;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Hunter.Game.HunterState;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class SidebarFooterTest {
    @Test
    public void footerIsLastAndHasNoDeletionLine() {
        SidebarService service = new SidebarService(new StubMessages());
        HunterState[] states = new HunterState[] {
                HunterState.WAITING,HunterState.COUNTDOWN,HunterState.RUNNING,
                HunterState.ENDING,HunterState.RESETTING,HunterState.DRAINING
        };
        for (HunterState state : states) {
            List<String> lines = service.buildLines(state,3,16,1,2,12,2,"ABCD1234");
            assertEquals("&e=+[&6 mc.moboxmc.cn &e]+=",lines.get(lines.size() - 1));
            for (String line : lines) {
                assertFalse(line.contains("\u00A7m"));
                assertFalse(line.contains("&m"));
            }
        }
    }

    private static final class StubMessages implements MessageService {
        @Override public String prefix() { return ""; }
        @Override public boolean contains(String key) { return true; }
        @Override public String raw(String key) { return key; }
        @Override public String get(String key,Object... args) { return "sidebar.footer".equals(key) ? "&e=+[&6 mc.moboxmc.cn &e]+=" : key; }
        @Override public String get(String key,Map<String,?> placeholders) { return key; }
        @Override public String getWithPrefix(String key,Object... args) { return key; }
        @Override public List<String> getList(String key) { return Collections.emptyList(); }
        @Override public void reload() { }
    }
}