package cn.oyzh.easyshell.util.llm;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.store.ShellConnectStore;

import java.util.List;

/**
 * LLM连接支持工具类
 *
 * @author oyzh
 * @since 2026-12-30
 */
public final class ShellLLMConnectUtil {

    /**
     * 构造ShellLLMConnectUtil实例
     */
    private ShellLLMConnectUtil() {
    }

    /**
     * 判断连接是否支持大模型
     *
     * @param connect 连接
     * @return 是否支持
     */
    public static boolean supports(ShellConnect connect) {
        return ShellConnectStore.isLLMSupported(connect);
    }

    /**
     * 加载支持大模型的连接
     *
     * @return 连接列表
     */
    public static List<ShellConnect> loadSupportedConnects() {
        return ShellConnectStore.INSTANCE.loadLLMSupported();
    }
}
