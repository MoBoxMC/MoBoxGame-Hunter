package org.moboxmc.MoBoxGame.Hunter.Util;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Hunter.Message.HunterMessageService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class HunterTextTest {
    @Test
    public void mapPlaceholdersAreReplacedWithPrefix() {
        MessageService messages = new StubMessageService("\u00A7b[墨盒次元] \u00A7r");
        Map<String,Object> values = new java.util.HashMap<String,Object>();
        values.put("player","Moss");
        values.put("online","3");
        assertEquals("\u00A7b[墨盒次元] \u00A7rMoss/3",HunterText.prefixed(messages,"test",values));
    }

    @Test
    public void globalPrefixWinsAndLegacyFallbackIsCompatible() {
        HunterMessageService global = new HunterMessageService(new StubMessageService("\u00A7b[墨盒次元] \u00A7r"));
        HunterMessageService legacy = new HunterMessageService(new StubMessageService("\u00A7b[MoBoxGame] \u00A7r"));
        HunterMessageService custom = new HunterMessageService(new StubMessageService("\u00A76[Custom] \u00A7r"));
        assertEquals("\u00A7b[墨盒次元] \u00A7r",global.prefix());
        assertEquals("\u00A7b[墨盒次元] \u00A7r",legacy.prefix());
        assertEquals("\u00A76[Custom] \u00A7r",custom.prefix());
    }

    private static final class StubMessageService implements MessageService {
        private final String prefix;

        private StubMessageService(String prefix) {
            this.prefix = prefix;
        }

        @Override public String prefix() { return prefix; }
        @Override public boolean contains(String key) { return true; }
        @Override public String raw(String key) { return "{player}/{online}"; }
        @Override public String get(String key,Object... args) { return raw(key); }
        @Override public String get(String key,Map<String,?> placeholders) {
            String value = raw(key);
            if (placeholders != null) {
                for (Map.Entry<String,?> entry : placeholders.entrySet()) {
                    value = value.replace("{" + entry.getKey() + "}",String.valueOf(entry.getValue()));
                }
            }
            return value;
        }
        @Override public String getWithPrefix(String key,Object... args) { return prefix + get(key,args); }
        @Override public List<String> getList(String key) { return Collections.emptyList(); }
        @Override public void reload() { }
    }
}