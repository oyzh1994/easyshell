package cn.oyzh.easyshell.mongo.bucket;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.util.mongo.ShellMongoRecordUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import com.mongodb.client.gridfs.model.GridFSFile;
import org.bson.BsonValue;
import org.bson.Document;

import java.util.Date;

/**
 *
 * @author oyzh
 * @since 2026-07-02
 */
public class MongoBucketFile implements ShellFile {

    private String dbName;

    private String bucketName;

    private long length;

    private BsonValue id;

    private int chunkSize;

    private String fileName;

    private Date uploadDate;

    private Document metadata;

    /**
     * 获取数据库名称
     *
     * @return 获取到的数据库名称
     */
    public String getDbName() {
        return dbName;
    }

    /**
     * 设置数据库名称
     *
     * @param dbName 数据库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 获取Bucket名称
     *
     * @return 获取到的Bucket名称
     */
    public String getBucketName() {
        return bucketName;
    }

    /**
     * 设置Bucket名称
     *
     * @param bucketName bucket名称
     */
    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    /**
     * 获取长度
     *
     * @return 获取到的长度
     */
    public long getLength() {
        return length;
    }

    /**
     * 设置长度
     *
     * @param length 长度
     */
    public void setLength(long length) {
        this.length = length;
    }

    /**
     * 获取标识
     *
     * @return 获取到的标识
     */
    public BsonValue getId() {
        return id;
    }

    /**
     * 设置标识
     *
     * @param id 标识
     */
    public void setId(BsonValue id) {
        this.id = id;
    }

    /**
     * 获取数据块大小
     *
     * @return 获取到的数据块大小
     */
    public int getChunkSize() {
        return chunkSize;
    }

    /**
     * 设置数据块大小
     *
     * @param chunkSize 数据块大小
     */
    public void setChunkSize(int chunkSize) {
        this.chunkSize = chunkSize;
    }

    @Override
    public String getFileName() {
        return fileName;
    }

    @Override
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    /**
     * 获取上传日期
     *
     * @return 获取到的上传日期
     */
    public Date getUploadDate() {
        return uploadDate;
    }

    /**
     * 设置上传日期
     *
     * @param uploadDate 上传日期
     */
    public void setUploadDate(Date uploadDate) {
        this.uploadDate = uploadDate;
    }

    /**
     * 获取Metadata
     *
     * @return 获取到的Metadata
     */
    public Document getMetadata() {
        return metadata;
    }

    /**
     * 设置Metadata
     *
     * @param metadata 参数
     */
    public void setMetadata(Document metadata) {
        this.metadata = metadata;
    }

    /**
     * 获取MetadataJSON
     *
     * @return 获取到的MetadataJSON
     */
    public String getMetadataJson() {
        return metadata == null ? "" : JSONUtil.toJson(this.metadata);
    }

    /**
     * 获取数据块大小文本
     *
     * @return 获取到的数据块大小文本
     */
    public String getChunkSizeText() {
        return NumberUtil.formatSize(this.chunkSize, 2);
    }

    /**
     * 获取添加时间
     *
     * @return 获取到的添加时间
     */
    public String getAddTime() {
        return ShellMongoUtil.DATE_FORMAT.format(this.uploadDate);
    }

    /**
     * 获取标识文本
     *
     * @return 获取到的标识文本
     */
    public String getIdText() {
        return ShellMongoRecordUtil.idValue(this.id).toString();
    }

    @Override
    public boolean isDirectory() {
        return false;
    }

    @Override
    public String getParentPath() {
        return this.dbName + "@" + this.bucketName;
    }

    @Override
    public String getPermissions() {
        return "";
    }

    @Override
    public void setPermissions(String permissions) {

    }

    @Override
    public String getModifyTime() {
        return DateHelper.formatDateTime(this.uploadDate);
    }

    @Override
    public void setModifyTime(String modifyTime) {
        this.uploadDate = DateHelper.parseDateTime(modifyTime);
    }

    @Override
    public boolean isFile() {
        return true;
    }

    @Override
    public boolean isLink() {
        return false;
    }

    @Override
    public String getOwner() {
        return "";
    }

    @Override
    public String getGroup() {
        return "";
    }

    @Override
    public long getFileSize() {
        return this.length;
    }

    /**
     * 获取长度文本
     *
     * @return 获取到的长度文本
     */
    public String getLengthText() {
        return NumberUtil.formatSize(this.length, 2);
    }

    @Override
    public void setFileSize(long fileSize) {
        this.length = fileSize;
    }

    /**
     * 获取
     *
     * @param file 文件
     * @return 处理结果
     */
    public static MongoBucketFile of(GridFSFile file) {
        MongoBucketFile bucketFile = new MongoBucketFile();
        bucketFile.setId(file.getId());
        bucketFile.setLength(file.getLength());
        bucketFile.setFileName(file.getFilename());
        bucketFile.setMetadata(file.getMetadata());
        bucketFile.setChunkSize(file.getChunkSize());
        bucketFile.setUploadDate(file.getUploadDate());
        return bucketFile;
    }

    @Override
    public void copy(ShellFile t1) {
        if (t1 instanceof MongoBucketFile f1) {
            this.length = f1.length;
            this.fileName = f1.fileName;
            this.metadata = f1.metadata;
            this.chunkSize = f1.chunkSize;
        }
    }

    @Override
    public void destroy() {

    }
}
