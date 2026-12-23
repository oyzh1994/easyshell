package cn.oyzh.easyshell.etcd;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;

/**
 * etcd连接扩展选项。
 *
 * <p>选项保存在连接记录的 {@link ShellConnect#getExtras()} 扩展字段中，不新增连接表字段：
 * {@link #EXTRA_API_PREFIX}（网关前缀，默认 {@link #DEFAULT_API_PREFIX}）。
 * etcd 3.4 及以上为 /v3，3.3 为 /v3beta，3.2 及以前为 /v3alpha。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public final class ShellEtcdOptions {

    /**
     * 网关前缀扩展键
     */
    public static final String EXTRA_API_PREFIX = "etcdApiPrefix";

    /**
     * 默认网关前缀
     */
    public static final String DEFAULT_API_PREFIX = "/v3";

    /**
     * 私有构造
     */
    private ShellEtcdOptions() {
    }

    /**
     * 获取网关前缀
     *
     * @param connect 连接
     * @return 网关前缀，缺失或非法返回默认值 /v3
     */
    public static String getApiPrefix(ShellConnect connect) {
        String value = connect == null ? null : connect.getExtra(EXTRA_API_PREFIX);
        return normalizeApiPrefix(value);
    }

    /**
     * 写入网关前缀
     *
     * @param connect   连接
     * @param apiPrefix 网关前缀
     */
    public static void setApiPrefix(ShellConnect connect, String apiPrefix) {
        if (connect != null) {
            connect.putExtra(EXTRA_API_PREFIX, normalizeApiPrefix(apiPrefix));
        }
    }

    /**
     * 规范化网关前缀
     *
     * @param apiPrefix 网关前缀
     * @return 规范化后的前缀，非法值回退默认值
     */
    public static String normalizeApiPrefix(String apiPrefix) {
        if (StringUtil.isBlank(apiPrefix)) {
            return DEFAULT_API_PREFIX;
        }
        String prefix = apiPrefix.trim();
        if (!prefix.startsWith("/")) {
            prefix = "/" + prefix;
        }
        while (prefix.endsWith("/") && prefix.length() > 1) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        return prefix;
    }
}