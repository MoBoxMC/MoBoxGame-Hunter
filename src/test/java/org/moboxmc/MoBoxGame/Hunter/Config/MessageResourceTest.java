package org.moboxmc.MoBoxGame.Hunter.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class MessageResourceTest {
    private static final Pattern KEY_PATTERN = Pattern.compile("(?:messages\\.get|messages\\.getWithPrefix|broadcast)\\(\"([^\"]+)\"");

    @Test
    public void messagesYamlParsesAndContainsReferencedKeys() throws Exception {
        Map<String,Object> root = loadYaml(new File("src/main/resources/moboxgame/hunter/messages.yml"));
        assertNotNull(root);
        assertEquals("&b[MoBoxGame] &r",root.get("prefix"));
        String footer = String.valueOf(valueAt(root,"sidebar.footer"));
        assertEquals("&e=+[&e mc.moboxmc.cn &e]+=",footer);
        assertFalse(footer.contains("&m"));
        assertFalse(footer.contains("\u00A7m"));
        Set<String> keys = new HashSet<String>();
        collect(new File("src/main/java"),keys);
        List<String> missing = new ArrayList<String>();
        for (String key : keys) {
            if (key.endsWith(".")) {
                if (!hasPrefix(root,key)) {
                    missing.add(key + "*");
                }
            } else if (!hasKey(root,key)) {
                missing.add(key);
            }
        }
        assertTrue("缺少消息键：" + missing,missing.isEmpty());
    }

    @Test
    public void configYamlParsesAndUsesLibReturnPathByDefault() throws Exception {
        Map<String,Object> root = loadYaml(new File("src/main/resources/moboxgame/hunter/config.yml"));
        assertNotNull(root);
        assertTrue(root.containsKey("game"));
        assertTrue(root.containsKey("spawns"));
        assertEquals(Boolean.TRUE,valueAt(root,"return.send-lib-message"));
        assertEquals(Boolean.FALSE,valueAt(root,"return.send-bungee-connect"));
        assertEquals(Integer.valueOf(3),valueAt(root,"game.min-players"));
        assertEquals(Integer.valueOf(16),valueAt(root,"game.max-players"));
        assertEquals(Integer.valueOf(30),valueAt(root,"game.countdown-seconds"));
        assertEquals(Integer.valueOf(75),valueAt(root,"game.countdown-shorten-percent"));
        assertEquals(Integer.valueOf(15),valueAt(root,"game.countdown-short-seconds"));
        assertEquals(Integer.valueOf(3),valueAt(root,"roles.runner-parts"));
        assertEquals(Integer.valueOf(7),valueAt(root,"roles.hunter-parts"));
        assertEquals(Integer.valueOf(2),valueAt(root,"game.waiting-title-interval-seconds"));
        assertEquals("NETHER_STAR",valueAt(root,"waiting-menu.item"));
        assertEquals(Integer.valueOf(4),valueAt(root,"waiting-menu.slot"));
        assertEquals(Integer.valueOf(0),valueAt(root,"waiting-menu.none-choice-slot"));
        assertEquals(Boolean.TRUE,valueAt(root,"menus.enabled"));
        assertEquals(Boolean.TRUE,valueAt(root,"sidebar.enabled"));
        assertEquals("moboxgame.hunter.role.vip-priority",valueAt(root,"roles.vip-priority-permission"));
        assertEquals(Integer.valueOf(1),valueAt(root,"sidebar.refresh-seconds"));
        String text = new String(java.nio.file.Files.readAllBytes(
                new File("src/main/resources/moboxgame/hunter/config.yml").toPath()),StandardCharsets.UTF_8);
        assertTrue(text.contains("#"));
    }

    @Test
    public void pluginYamlUsesUnifiedHunterPermissions() throws Exception {
        Map<String,Object> root = loadYaml(new File("src/main/resources/plugin.yml"));
        @SuppressWarnings("unchecked")
        Map<String,Object> permissions = (Map<String,Object>) valueAt(root,"permissions");
        assertTrue(permissions.containsKey("moboxgame.hunter.play"));
        assertTrue(permissions.containsKey("moboxgame.hunter.admin"));
        assertFalse(permissions.containsKey("moboxgame.game." + "hunter"));
        assertFalse(permissions.containsKey("moboxgame.admin." + "hunter"));
        assertTrue(permissions.containsKey("moboxgame.hunter.role.vip-priority"));
        assertEquals("false",((java.util.Map<?,?>)permissions.get("moboxgame.hunter.role.vip-priority")).get("default").toString());
        @SuppressWarnings("unchecked")
        java.util.List<String> depends = (java.util.List<String>) valueAt(root,"depend");
        assertTrue(depends.contains("MoBoxGame-Lib"));
        @SuppressWarnings("unchecked")
        java.util.List<String> softDepends = (java.util.List<String>) valueAt(root,"softdepend");
        assertTrue(softDepends.contains("MoBoxGame-Menu"));
        assertTrue(softDepends.contains("MoBoxGame-Tab"));
        assertEquals("0.2.0",valueAt(root,"version"));
    }

    @Test
    public void pomUsesProvidedSharedLibWithoutShade() throws Exception {
        String pom = new String(java.nio.file.Files.readAllBytes(
                new File("pom.xml").toPath()),StandardCharsets.UTF_8);
        Pattern libDependency = Pattern.compile(
                "(?s)<artifactId>MoBoxGame-Lib-Spigot</artifactId>\\s*<version>[^<]+</version>\\s*<scope>provided</scope>");
        assertTrue(libDependency.matcher(pom).find());
        Pattern tabDependency = Pattern.compile(
                "(?s)<artifactId>MoBoxGame-Tab</artifactId>\\s*<version>[^<]+</version>\\s*<scope>provided</scope>");
        assertTrue(tabDependency.matcher(pom).find());
        Pattern menuDependency = Pattern.compile(
                "(?s)<artifactId>MoBoxGame-Menu</artifactId>\\s*<version>[^<]+</version>\\s*<scope>provided</scope>");
        assertTrue(menuDependency.matcher(pom).find());
        assertTrue(pom.contains("<version>0.2.0</version>"));
        assertFalse(pom.contains("maven-" + "shade-plugin"));
        assertFalse(pom.contains("snake" + "yaml"));
        assertFalse(pom.contains("org." + "yaml"));
        String main = new String(java.nio.file.Files.readAllBytes(
                new File("src/main/java/org/moboxmc/MoBoxGame/Hunter/MoBoxGameHunter.java").toPath()),
                StandardCharsets.UTF_8);
        assertTrue(main.contains("Bukkit.getServicesManager().load(LibApi.class)"));
        assertFalse(main.contains("new " + "MoBoxGameLib"));
        assertFalse(main.contains("lib." + "start()"));
        assertFalse(main.contains("lib." + "stop()"));
        assertFalse(main.contains("lib." + "reload()"));
    }
    private Map<String,Object> loadYaml(File file) {
        return new YamlConfig(file.toPath()).asMap();
    }

    private void collect(File dir,Set<String> keys) throws Exception {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                collect(file,keys);
            } else if (file.getName().endsWith(".java")) {
                String text = new String(java.nio.file.Files.readAllBytes(file.toPath()),StandardCharsets.UTF_8);
                Matcher matcher = KEY_PATTERN.matcher(text);
                while (matcher.find()) {
                    keys.add(matcher.group(1));
                }
            }
        }
    }

    private boolean hasKey(Map<String,Object> root,String path) {
        return valueAt(root,path) != null;
    }

    @SuppressWarnings("unchecked")
    private Object valueAt(Map<String,Object> root,String path) {
        String[] parts = path.split("\\.");
        Object current = root;
        for (String part : parts) {
            if (!(current instanceof Map)) {
                return null;
            }
            current = ((Map<String,Object>) current).get(part);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    @SuppressWarnings("unchecked")
    private boolean hasPrefix(Map<String,Object> root,String prefix) {
        String[] parts = prefix.substring(0,prefix.length() - 1).split("\\.");
        Object current = root;
        for (String part : parts) {
            if (!(current instanceof Map)) {
                return false;
            }
            current = ((Map<String,Object>) current).get(part);
        }
        return current instanceof Map && !((Map<String,Object>) current).isEmpty();
    }
}
