package cn.oyzh.easyshell.util;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.ProcessUtil;
import cn.oyzh.fx.plus.window.StageManager;

import java.io.IOException;

/**
 * @author oyzh
 * @since 2025-03-03
 */
public class ShellProcessUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellProcessUtil() {
    }

    /**
     * 重启应用
     */
    public static void restartApplication() {
        try {
            ProcessUtil.restartApplication2(100, StageManager::exit);
        } catch (IOException ex) {
            JulLog.error("Exception caught", ex);
            JulLog.error("restartApplication error:{}", ex.getMessage(), ex);
        }
    }

}
