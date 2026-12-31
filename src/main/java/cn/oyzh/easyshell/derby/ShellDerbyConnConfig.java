package cn.oyzh.easyshell.derby;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnConfig;

import java.nio.file.Path;

/**
 * Derby 连接配置。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDerbyConnConfig extends DBConnConfig {

    /**
     * 连接模式：file=嵌入式目录，tcp=网络服务器，mem=内存库
     */
    private String urlMode = "file";

    /**
     * 是否只读
     */
    private boolean readOnly;

    /**
     * 数据库不存在时是否创建（create=true）
     */
    private boolean createIfMissing;

    /**
     * 获取连接模式。
     *
     * @return 连接模式：file/tcp/mem
     */
    public String getUrlMode() {
        return StringUtil.isBlank(this.urlMode) ? "file" : this.urlMode;
    }

    /**
     * 设置连接模式。
     *
     * @param urlMode 连接模式
     */
    public void setUrlMode(String urlMode) {
        this.urlMode = urlMode;
    }

    /**
     * 是否嵌入式模式。
     *
     * @return 结果
     */
    public boolean isFileMode() {
        return "file".equalsIgnoreCase(this.getUrlMode());
    }

    /**
     * 是否内存模式。
     *
     * @return 结果
     */
    public boolean isMemMode() {
        return "mem".equalsIgnoreCase(this.getUrlMode());
    }

    /**
     * 是否网络模式。
     *
     * @return 结果
     */
    public boolean isTcpMode() {
        return "tcp".equalsIgnoreCase(this.getUrlMode());
    }

    /**
     * 获取规范化后的嵌入式数据库目录路径。Derby 嵌入式库是一个目录，
     * 目录内包含 service.properties、seg0 等数据库文件。
     *
     * @return 数据库目录
     */
    public Path resolveFilePath() {
        return ShellDerbyHelper.databasePath(this.getHost());
    }

    /**
     * 获取 Derby 数据库实际目录。
     *
     * @return 实际目录
     */
    public Path actualFilePath() {
        return this.resolveFilePath();
    }

    /**
     * 是否只读。
     *
     * @return 结果
     */
    public boolean isReadOnly() {
        return this.readOnly;
    }

    /**
     * 设置只读。
     *
     * @param readOnly 是否只读
     */
    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    /**
     * 数据库不存在时是否创建。
     *
     * @return 结果
     */
    public boolean isCreateIfMissing() {
        return this.createIfMissing;
    }

    /**
     * 设置数据库不存在时是否创建。
     *
     * @param createIfMissing 是否创建
     */
    public void setCreateIfMissing(boolean createIfMissing) {
        this.createIfMissing = createIfMissing;
    }
}
