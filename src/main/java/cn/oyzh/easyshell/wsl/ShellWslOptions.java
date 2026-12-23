package cn.oyzh.easyshell.wsl;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;

/**
 * WSL 连接扩展选项。
 *
 * <p>选项保存在连接记录的 {@link ShellConnect#getExtras()} 扩展字段中，不新增连接表字段：
 * {@link #EXTRA_WORKING_DIR}（启动目录）。</p>
 *
 * @author oyzh
 * @since 2026-12-23
 */
public final class ShellWslOptions {

    /**
     * 启动目录扩展键
     */
    public static final String EXTRA_WORKING_DIR = "wslWorkingDir";

    /**
     * 私有构造
     */
    private ShellWslOptions() {
    }

    /**
     * 获取启动目录
     *
     * @param connect 连接
     * @return 启动目录，未配置返回 null
     */
    public static String getWorkingDir(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_WORKING_DIR);
        return value == null ? null : value.toString();
    }

    /**
     * 设置启动目录
     *
     * @param connect    连接
     * @param workingDir 启动目录，空白清空配置
     */
    public static void setWorkingDir(ShellConnect connect, String workingDir) {
        if (connect != null) {
            connect.putExtra(EXTRA_WORKING_DIR, StringUtil.isBlank(workingDir) ? null : workingDir.trim());
        }
    }
}
