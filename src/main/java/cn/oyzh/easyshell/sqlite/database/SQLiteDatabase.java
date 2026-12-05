package cn.oyzh.easyshell.sqlite.database;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;

/**
 * SQLite数据库
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteDatabase extends DBObject implements DBDatabase {

    /**
     * 版本
     */
    private String version;

    /**
     * 文件路径
     */
    private String filePath;

    /**
     * 文件大小
     */
    private long fileSize;

    /**
     * 页大小
     */
    private int pageSize;

    /**
     * 页数
     */
    private long pageCount;

    /**
     * 编码
     */
    private String encoding;

    /**
     * 日志模式
     */
    private String journalMode;

    /**
     * 是否启用外键
     */
    private boolean foreignKeys;

    /**
     * 同步模式
     */
    private String synchronous;

    /**
     * 是否只读
     */
    private boolean readOnly;

    /**
     * 获取版本
     *
     * @return 获取到的版本
     */
    public String getVersion() {
        return this.version;
    }

    /**
     * 设置版本
     *
     * @param version 版本
     */
    public void setVersion(String version) {
        this.version = version;
    }

    /**
     * 获取文件路径
     *
     * @return 获取到的文件路径
     */
    public String getFilePath() {
        return this.filePath;
    }

    /**
     * 设置文件路径
     *
     * @param filePath 文件路径
     */
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    /**
     * 获取文件大小
     *
     * @return 获取到的文件大小
     */
    public long getFileSize() {
        return this.fileSize;
    }

    /**
     * 设置文件大小
     *
     * @param fileSize 文件大小
     */
    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    /**
     * 获取Page大小
     *
     * @return 获取到的Page大小
     */
    public int getPageSize() {
        return this.pageSize;
    }

    /**
     * 设置Page大小
     *
     * @param pageSize page大小
     */
    public void setPageSize(int pageSize) {
        this.pageSize = pageSize;
    }

    /**
     * 获取Page数量
     *
     * @return 获取到的Page数量
     */
    public long getPageCount() {
        return this.pageCount;
    }

    /**
     * 设置Page数量
     *
     * @param pageCount page数量
     */
    public void setPageCount(long pageCount) {
        this.pageCount = pageCount;
    }

    /**
     * 获取编码
     *
     * @return 获取到的编码
     */
    public String getEncoding() {
        return this.encoding;
    }

    /**
     * 设置编码
     *
     * @param encoding 编码
     */
    public void setEncoding(String encoding) {
        this.encoding = encoding;
    }

    /**
     * 获取Journal模式
     *
     * @return 获取到的Journal模式
     */
    public String getJournalMode() {
        return this.journalMode;
    }

    /**
     * 设置Journal模式
     *
     * @param journalMode journal模式
     */
    public void setJournalMode(String journalMode) {
        this.journalMode = journalMode;
    }

    /**
     * 判断是否为ForeignKeys
     *
     * @return 是否满足条件
     */
    public boolean isForeignKeys() {
        return this.foreignKeys;
    }

    /**
     * 设置ForeignKeys
     *
     * @param foreignKeys foreignKeys
     */
    public void setForeignKeys(boolean foreignKeys) {
        this.foreignKeys = foreignKeys;
    }

    /**
     * 获取Synchronous
     *
     * @return 获取到的Synchronous
     */
    public String getSynchronous() {
        return this.synchronous;
    }

    /**
     * 设置Synchronous
     *
     * @param synchronous 参数
     */
    public void setSynchronous(String synchronous) {
        this.synchronous = synchronous;
    }

    /**
     * 判断是否为读取Only
     *
     * @return 是否满足条件
     */
    public boolean isReadOnly() {
        return this.readOnly;
    }

    /**
     * 设置读取Only
     *
     * @param readOnly 读取Only
     */
    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }
}
