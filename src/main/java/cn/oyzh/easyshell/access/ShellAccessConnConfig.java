package cn.oyzh.easyshell.access;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * Microsoft Access 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：Access 为单文件数据库，{@code filePath} 保存规范化后的绝对路径，
 * 这里自行承载 URL（含附加参数）以及按需创建、只读等 Access 专有连接选项，
 * 只读与按需创建由客户端/连接管理器在执行层控制。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellAccessConnConfig extends DBConnConfig {

    /**
     * JDBC URL
     */
    private String url;

    /**
     * 数据库文件绝对路径
     */
    private String filePath;

    /**
     * 文件不存在时是否创建
     */
    private boolean createIfMissing;

    /**
     * 是否只读
     */
    private boolean readOnly;

    /**
     * 获取 JDBC URL
     *
     * @return JDBC URL
     */
    public String getUrl() {
        return this.url;
    }

    /**
     * 设置 JDBC URL
     *
     * @param url JDBC URL
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * 获取数据库文件绝对路径
     *
     * @return 文件路径
     */
    public String getFilePath() {
        return this.filePath;
    }

    /**
     * 设置数据库文件绝对路径
     *
     * @param filePath 文件路径
     */
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    /**
     * 是否文件不存在时创建
     *
     * @return 结果
     */
    public boolean isCreateIfMissing() {
        return this.createIfMissing;
    }

    /**
     * 设置文件不存在时是否创建
     *
     * @param createIfMissing 结果
     */
    public void setCreateIfMissing(boolean createIfMissing) {
        this.createIfMissing = createIfMissing;
    }

    /**
     * 是否只读
     *
     * @return 结果
     */
    public boolean isReadOnly() {
        return this.readOnly;
    }

    /**
     * 设置是否只读
     *
     * @param readOnly 结果
     */
    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }
}
