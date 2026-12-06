package org.moboxmc.MoBoxGame.Hunter.Config;

import org.bukkit.plugin.java.JavaPlugin;
import org.moboxmc.MoBoxGame.Lib.Config.Config;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigService;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Hunter 自己的双文件配置服务。
 *
 * 共享 Lib 插件无法读取 Hunter JAR 内的模板资源，因此模板释放必须使用 Hunter 自身类加载器。
 */
@SuppressWarnings("deprecation")
public final class HunterConfigService implements ConfigService {
    private static final String CONFIG_RESOURCE = "moboxgame/hunter/config.yml";
    private static final String MESSAGES_RESOURCE = "moboxgame/hunter/messages.yml";

    private final JavaPlugin plugin;
    private final Path dataDirectory;
    private final Yaml yaml;
    private YamlConfig config;
    private YamlConfig messages;
    private Path messagesPath;

    public HunterConfigService(JavaPlugin plugin) {
        if (plugin == null) {
            throw new ConfigException("插件实例不能为空");
        }
        this.plugin = plugin;
        this.dataDirectory = plugin.getDataFolder().toPath().toAbsolutePath().normalize();
        this.yaml = new Yaml(new SafeConstructor());
        Path configPath = dataDirectory.resolve("config.yml");
        copyIfMissing(configPath,CONFIG_RESOURCE);
        this.config = new YamlConfig(configPath,yaml);
        this.messagesPath = resolveInsideDataDirectory(config.getString("messages.file","messages.yml"));
        copyIfMissing(messagesPath,MESSAGES_RESOURCE);
        this.messages = new YamlConfig(messagesPath,yaml);
    }

    @Override
    public Path getDataDirectory() {
        return dataDirectory;
    }

    @Override
    public Config getConfig() {
        return config;
    }

    @Override
    public Config getMessages() {
        return messages;
    }

    @Override
    public void reload() {
        config.reload();
        String messagesFile = config.getString("messages.file","messages.yml");
        Path newMessagesPath = resolveInsideDataDirectory(messagesFile);
        if (!newMessagesPath.equals(messagesPath)) {
            copyIfMissing(newMessagesPath,MESSAGES_RESOURCE);
            messagesPath = newMessagesPath;
            messages = new YamlConfig(newMessagesPath,yaml);
        } else {
            messages.reload();
        }
    }

    private Path resolveInsideDataDirectory(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            fileName = "messages.yml";
        }
        Path resolved = dataDirectory.resolve(fileName).normalize();
        if (!resolved.startsWith(dataDirectory)) {
            throw new ConfigException("消息文件必须位于数据目录内：" + fileName);
        }
        return resolved;
    }

    private void copyIfMissing(Path target,String resourcePath) {
        if (Files.exists(target)) {
            return;
        }
        Path parent = target.toAbsolutePath().normalize().getParent();
        if (parent != null) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new ConfigException("创建 Hunter 配置目录失败：" + parent,e);
            }
        }
        InputStream input = plugin.getResource(resourcePath);
        if (input == null) {
            throw new ConfigException("找不到 Hunter 内置配置模板：" + resourcePath);
        }
        try {
            Files.copy(input,target,StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ConfigException("释放 Hunter 配置模板失败：" + target,e);
        } finally {
            try {
                input.close();
            } catch (IOException ignored) {
                //关闭失败不覆盖原始异常
            }
        }
    }
}