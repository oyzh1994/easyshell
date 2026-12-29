package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBObject;

/**
 * ClickHouse 数据库信息（单文件单 catalog）。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseDatabase extends DBObject implements DBDatabase {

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

    /**
     * 获取版本。
     *
     * @return 处理结果。
     */
    public String getVersion() {
        return this.version;
    }

    /**
     * 设置版本。
     *
     * @param version 版本。
     */
    public void setVersion(String version) {
        this.version = version;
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
     * 获取文件大小。
     *
     * @return 处理结果。
     */
    public long getFileSize() {
        return this.fileSize;
    }

    /**
     * 设置文件大小。
     *
     * @param fileSize 文件大小。
     */
    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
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
     * 获取编码。
     *
     * @return 处理结果。
     */
    public String getEncoding() {
        return this.encoding;
    }

    /**
     * 设置编码。
     *
     * @param encoding 编码。
     */
    public void setEncoding(String encoding) {
        this.encoding = encoding;
    }

    /**
     * 获取TimeZone。
     *
     * @return 处理结果。
     */
    public String getTimeZone() {
        return this.timeZone;
    }

    /**
     * 设置TimeZone。
     *
     * @param timeZone 参数 timeZone。
     */
    public void setTimeZone(String timeZone) {
        this.timeZone = timeZone;
    }
}