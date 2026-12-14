package org.moboxmc.MoBoxGame.Hunter.Message;

import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.List;
import java.util.Map;

/**
 * Hunter 消息服务包装。
 *
 * 兼容旧默认前缀 [MoBoxGame]，在不修改用户 messages.yml 的情况下切换到当前品牌前缀；
 * 用户明确配置的其他前缀保持不变。
 */
public final class HunterMessageService implements MessageService {
    private static final String LEGACY_PREFIX = "\u00A7b[MoBoxGame] \u00A7r";
    private static final String BRAND_PREFIX = "\u00A7b[墨盒次元] \u00A7r";

    private final MessageService delegate;

    public HunterMessageService(MessageService delegate) {
        if (delegate == null) {
            throw new IllegalArgumentException("消息服务不能为空");
        }
        this.delegate = delegate;
    }

    @Override
    public String prefix() {
        String prefix = delegate.prefix();
        return LEGACY_PREFIX.equals(prefix) ? BRAND_PREFIX : prefix;
    }

    @Override
    public boolean contains(String key) {
        return delegate.contains(key);
    }

    @Override
    public String raw(String key) {
        return delegate.raw(key);
    }

    @Override
    public String get(String key, Object... args) {
        return delegate.get(key,args);
    }

    @Override
    public String get(String key, Map<String,?> placeholders) {
        return delegate.get(key,placeholders);
    }

    @Override
    public String getWithPrefix(String key, Object... args) {
        return prefix() + delegate.get(key,args);
    }

    @Override
    public List<String> getList(String key) {
        return delegate.getList(key);
    }

    @Override
    public void reload() {
        delegate.reload();
    }
}
