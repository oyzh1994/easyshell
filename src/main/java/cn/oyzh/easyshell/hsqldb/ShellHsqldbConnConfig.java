package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnConfig;

import java.nio.file.Path;

/**
 * Hsqldb 连接配置。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbConnConfig extends DBConnConfig {

    /**
     * 连接模式：file=本地文件，mem=内存库，tcp=HSQLDB Server
     */
    private String urlMode = "file";

    /**
     * 是否只读
     */
    private boolean readOnly;

    /**
     * 文件不存在时是否创建
     */
    private boolean createIfMissing;

    /**
     * 获取连接模式。
     *
     * @return 连接模式：file/mem/tcp
     */
    public String getUrlMode() {
        return StringUtil.blankToDefault(this.urlMode, "file");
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
     * 是否文件模式。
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
     * 是否 HSqlDB Server 模式。
     *
     * @return 结果
     */
    public boolean isTcpMode() {
        String mode = this.getUrlMode();
        return "tcp".equalsIgnoreCase(mode) || "hsql".equalsIgnoreCase(mode)
                || "server".equalsIgnoreCase(mode);
    }

    /**
     * 获取规范化后的数据库文件基名。文件模式下 host 为文件路径，
     * 自动剥离用户误带的 .script/.properties 等后缀。
     *
     * @return 文件基名
     */
    public Path resolveFilePath() {
        return ShellHsqldbHelper.databasePath(this.getHost());
    }

    /**
     * 获取 Hsqldb 实际使用的脚本文件。
     *
     * @return 实际文件路径
     */
    public Path actualFilePath() {
        return ShellHsqldbHelper.actualFile(this.resolveFilePath());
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
     * 文件不存在时是否创建。
     *
     * @return 结果
     */
    public boolean isCreateIfMissing() {
        return this.createIfMissing;
    }

    /**
     * 设置文件不存在时是否创建。
     *
     * @param createIfMissing 是否创建
     */
    public void setCreateIfMissing(boolean createIfMissing) {
        this.createIfMissing = createIfMissing;
    }
}
