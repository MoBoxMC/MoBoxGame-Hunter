package org.moboxmc.MoBoxGame.Hunter.Util;

import org.moboxmc.MoBoxGame.Lib.Message.MessageService;

import java.util.Map;

/**
 * Hunter 本地消息格式化工具。
 *
 * Lib 的 MessageService 接口只有 getWithPrefix(key, Object...)，
 * 不能直接接收命名占位符 Map，因此统一在此组合前缀与命名占位符。
 */
public final class HunterText {
    private HunterText() {
    }

    public static String prefixed(MessageService messages, String key, Map<String,?> placeholders) {
        if (messages == null) {
            return key;
        }
        return messages.prefix() + messages.get(key,placeholders);
    }
}
