package org.moboxmc.MoBoxGame.Hunter.config;

import org.junit.Test;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class MessageResourceTest {
    private static final Pattern KEY_PATTERN = Pattern.compile("(?:messages\\.get|messages\\.getWithPrefix|broadcast)\\(\"([^\"]+)\"");

    @Test
    public void messagesYamlParsesAndContainsReferencedKeys() throws Exception {
        Map<String,Object> root = loadYaml(new File("src/main/resources/moboxgame/hunter/messages.yml"));
        assertNotNull(root);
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
    public void configYamlParsesAndIsCommented() throws Exception {
        Map<String,Object> root = loadYaml(new File("src/main/resources/moboxgame/hunter/config.yml"));
        assertNotNull(root);
        assertTrue(root.containsKey("game"));
        assertTrue(root.containsKey("spawns"));
        String text = new String(java.nio.file.Files.readAllBytes(
                new File("src/main/resources/moboxgame/hunter/config.yml").toPath()),StandardCharsets.UTF_8);
        assertTrue(text.contains("#"));
    }

    @SuppressWarnings("unchecked")
    private Map<String,Object> loadYaml(File file) throws Exception {
        Reader reader = new InputStreamReader(new FileInputStream(file),StandardCharsets.UTF_8);
        try {
            Object loaded = new Yaml(new SafeConstructor()).load(reader);
            return (Map<String,Object>) loaded;
        } finally {
            reader.close();
        }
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

    @SuppressWarnings("unchecked")
    private boolean hasKey(Map<String,Object> root,String path) {
        String[] parts = path.split("\\.");
        Object current = root;
        for (String part : parts) {
            if (!(current instanceof Map)) {
                return false;
            }
            current = ((Map<String,Object>) current).get(part);
            if (current == null) {
                return false;
            }
        }
        return true;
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