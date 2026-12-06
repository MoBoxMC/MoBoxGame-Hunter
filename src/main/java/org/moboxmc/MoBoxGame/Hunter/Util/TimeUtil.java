package org.moboxmc.MoBoxGame.Hunter.Util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 游戏内时间与倒计时格式化工具。
 */
public final class TimeUtil {
    private TimeUtil() {
    }

    public static int secondsLeft(long deadlineMillis, long nowMillis) {
        long left = deadlineMillis - nowMillis;
        if (left <= 0L) {
            return 0;
        }
        return (int) Math.ceil(left / 1000.0D);
    }

    public static String matchTimestamp(long millis) {
        return new SimpleDateFormat("yyyyMMdd-HHmmss",Locale.ROOT).format(new Date(millis));
    }
}