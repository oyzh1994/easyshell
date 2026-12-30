package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Hsqldb数据库
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbDatabase extends DBObject implements DBDatabase {

    /**
     * 版本
     */
    private String version;

    /**
     * 产品名
     */
    private String product;

    /**
     * 文件路径或内存标识
     */
    private String filePath;

    /**
     * 文件大小，仅文件模式
     */
    private long fileSize;

    /**
     * 用户名
     */
    private String user;

    /**
     * 默认 schema
     */
    private String schema;

    /**
     * 是否只读
     */
    private boolean readOnly;

    /**
     * 事务隔离级别
     */
    private String isolationLevel;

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
     * 获取Product
     *
     * @return 获取到的Product
     */
    public String getProduct() {
        return this.product;
    }

    /**
     * 设置Product
     *
     * @param product 参数
     */
    public void setProduct(String product) {
        this.product = product;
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
     * 获取用户
     *
     * @return 获取到的用户
     */
    public String getUser() {
        return this.user;
    }

    /**
     * 设置用户
     *
     * @param user 用户
     */
    public void setUser(String user) {
        this.user = user;
    }

    /**
     * 获取Schema
     *
     * @return 获取到的Schema
     */
    public String getSchema() {
        return this.schema;
    }

    /**
     * 设置Schema
     *
     * @param schema 参数
     */
    public void setSchema(String schema) {
        this.schema = schema;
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

    /**
     * 获取Isolation级别
     *
     * @return 获取到的Isolation级别
     */
    public String getIsolationLevel() {
        return this.isolationLevel;
    }

    /**
     * 设置Isolation级别
     *
     * @param isolationLevel isolation级别
     */
    public void setIsolationLevel(String isolationLevel) {
        this.isolationLevel = isolationLevel;
    }

}
