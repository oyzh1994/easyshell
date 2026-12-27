package cn.oyzh.easyshell.duckdb;

import cn.oyzh.fx.db.conn.DBConnConfig;

/**
 * DuckDB 连接配置。
 * <p>
 * 独立于通用 JDBC 兼容模式：DuckDB 为单文件（或内存）嵌入式数据库，
 * {@code filePath} 保存规范化后的绝对路径，空值表示内存库；只读与按需创建
 * 由连接管理器/客户端在连接与执行层控制。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellDuckdbConnConfig extends DBConnConfig {

    /**
     * JDBC URL
     */
    private String url;

    /**
     * 数据库文件绝对路径，内存库为 null
     */
    private String filePath;

    /**
     * 是否内存库
     */
    private boolean memory;

    /**
     * 数据库名称（catalog）
     */
    private String databaseName;

    /**
     * 文件不存在时是否创建
     */
    private boolean createIfMissing;

    /**
     * 是否只读
     */
    private boolean readOnly;

    /**
     * 获取URL。
     *
     * @return 处理结果。
     */
    public String getUrl() {
        return this.url;
    }

    /**
     * 设置URL。
     *
     * @param url URL。
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * 获取文件路径。
     *
     * @return 处理结果。
     */
    public String getFilePath() {
        return this.filePath;
    }

    /**
     * 设置文件路径。
     *
     * @param filePath 文件路径。
     */
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    /**
     * 判断是否Memory。
     *
     * @return 判断结果。
     */
    public boolean isMemory() {
        return this.memory;
    }

    /**
     * 设置Memory。
     *
     * @param memory 参数 memory。
     */
    public void setMemory(boolean memory) {
        this.memory = memory;
    }

    /**
     * 获取数据库名称。
     *
     * @return 处理结果。
     */
    public String getDatabaseName() {
        return this.databaseName;
    }

    /**
     * 设置数据库名称。
     *
     * @param databaseName 数据库名称。
     */
    public void setDatabaseName(String databaseName) {
        this.databaseName = databaseName;
    }

    /**
     * 判断是否CreateIfMissing。
     *
     * @return 判断结果。
     */
    public boolean isCreateIfMissing() {
        return this.createIfMissing;
    }

    /**
     * 设置CreateIfMissing。
     *
     * @param createIfMissing 参数 createIfMissing。
     */
    public void setCreateIfMissing(boolean createIfMissing) {
        this.createIfMissing = createIfMissing;
    }

    /**
     * 判断是否ReadOnly。
     *
     * @return 判断结果。
     */
    public boolean isReadOnly() {
        return this.readOnly;
    }

    /**
     * 设置ReadOnly。
     *
     * @param readOnly 参数 readOnly。
     */
    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }
}