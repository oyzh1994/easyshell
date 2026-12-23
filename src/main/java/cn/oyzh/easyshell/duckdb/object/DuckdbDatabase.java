package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;

/**
 * DuckDB 数据库信息（单文件单 catalog）。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DuckdbDatabase extends DBObject implements DBDatabase {

    /**
     * 版本
     */
    private String version;

    /**
     * 文件路径，内存库为 null
     */
    private String filePath;

    /**
     * 文件大小（字节）
     */
    private long fileSize;

    /**
     * 是否只读
     */
    private boolean readOnly;

    /**
     * 是否内存库
     */
    private boolean memory;

    /**
     * 编码
     */
    private String encoding;

    /**
     * 时区
     */
    private String timeZone;


    public String getVersion() {
        return this.version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getFilePath() {
        return this.filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public long getFileSize() {
        return this.fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public boolean isReadOnly() {
        return this.readOnly;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    public boolean isMemory() {
        return this.memory;
    }

    public void setMemory(boolean memory) {
        this.memory = memory;
    }

    public String getEncoding() {
        return this.encoding;
    }

    public void setEncoding(String encoding) {
        this.encoding = encoding;
    }

    public String getTimeZone() {
        return this.timeZone;
    }

    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }
}