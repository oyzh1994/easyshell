package cn.oyzh.easyshell.s3;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.common.file.FileNameUtil;

import java.time.Instant;
import java.util.Date;

/**
 * s3文件
 *
 * @author oyzh
 * @since 2025-06-15
 */
public class ShellS3File implements ShellFile {

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 父路径
     */
    private String parentPath;

    //    /**
    //     * 桶
    //     */
    //    private Bucket bucket;
    //
    //    /**
    //     * 文件对象
    //     */
    //    private S3Object s3Object;
    //
    //    /**
    //     * 文件前缀
    //     */
    //    private CommonPrefix prefix;

    /**
     * 是否目录
     */
    private boolean directory;

    /**
     * 是否桶对象
     */
    private boolean bucketItem;

    /**
     * 桶名称
     */
    private String bucketName;

    /**
     * 最后修改时间
     */
    private Instant lastModified;

    /**
     * 文件大小
     */
    private Long fileSize;

    //    /**
    //     * 构造s3文件
    //     *
    //     * @param s3Object 文件对象
    //     * @param bucket   桶名称
    //     */
    //    public ShellS3File(S3Object s3Object, String bucket) {
    //        this.bucketName = bucket;
    //        this.s3Object = s3Object;
    //        this.directory = s3Object.key().endsWith("/");
    //        String key = s3Object.key();
    //        int index = key.lastIndexOf("/");
    //        if (index != -1) {
    //            this.fileName = key.substring(index + 1);
    //            this.parentPath = "/" + key.substring(0, index);
    //        } else {
    //            this.fileName = key;
    //            this.parentPath = "/";
    //        }
    //    }

    //    /**
    //     * 构造s3文件
    //     *
    //     * @param prefix 文件前缀
    //     * @param bucket 桶名称
    //     */
    //    public ShellS3File(CommonPrefix prefix, String bucket) {
    //        this.bucketName = bucket;
    //        this.prefix = prefix;
    //        String fPath = FileNameUtil.concat("/", prefix.prefix());
    //        if (fPath.endsWith("/")) {
    //            fPath = fPath.substring(0, fPath.length() - 1);
    //        }
    //        this.fileName = FileNameUtil.name(fPath);
    //        this.parentPath = FileNameUtil.parent(fPath);
    //    }

    //    /**
    //     * 构造s3文件
    //     *
    //     * @param bucket 桶
    //     */
    //    public ShellS3File(Bucket bucket) {
    //        this.bucket = bucket;
    //        this.fileName = bucket.name();
    //        this.parentPath = "/";
    //    }

    /**
     * 构造s3文件
     *
     * @param s3Path       s3路径
     * @param lastModified 最后修改时间
     * @param fileSize     文件大小
     */
    public ShellS3File(ShellS3Path s3Path, Instant lastModified, Long fileSize) {
        this.lastModified = lastModified;
        this.fileName = s3Path.fileName();
        this.bucketName = s3Path.bucketName();
        this.parentPath = s3Path.parentPath();
        this.fileSize = fileSize;
    }

    /**
     * 构造s3文件，不依赖s3 sdk
     *
     * @param bucketName   桶名称
     * @param parentPath   父路径
     * @param fileName     文件名称
     * @param directory    是否目录
     * @param fileSize     文件大小
     * @param lastModified 最后修改时间
     */
    public ShellS3File(String bucketName, String parentPath, String fileName, boolean directory, Long fileSize, Instant lastModified) {
        this.bucketName = bucketName;
        this.parentPath = parentPath;
        this.fileName = fileName;
        this.directory = directory;
        this.fileSize = fileSize;
        this.lastModified = lastModified;
    }

    /**
     * 构造s3桶文件，不依赖s3 sdk
     *
     * @param bucketName 桶名称
     * @return s3桶文件
     */
    public static ShellS3File ofBucket(String bucketName) {
        ShellS3File file = new ShellS3File(bucketName, "/", bucketName, true, 0L, null);
        file.bucketItem = true;
        return file;
    }

    @Override
    public boolean isFile() {
//        if (this.bucket != null || this.prefix != null || this.bucketItem || this.directory) {
//            return false;
//        }
//        if (this.s3Object != null) {
//            return !this.s3Object.key().endsWith("/");
//        }
//        return this.fileName != null;
        return !this.bucketItem && !this.directory && this.fileName != null;
    }

    @Override
    public boolean isLink() {
        return false;
    }

    @Override
    public String getOwner() {
        return "-";
    }

    @Override
    public String getGroup() {
        return "-";
    }

    @Override
    public long getFileSize() {
//        if (this.fileSize != null) {
//            return this.fileSize;
//        }
//        if (this.s3Object != null) {
//            return this.s3Object.size();
//        }
//        return 0;
        return this.fileSize == null ? 0 : this.fileSize;
    }

    @Override
    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    @Override
    public String getFileName() {
        return this.fileName;
    }

    @Override
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public boolean isDirectory() {
//        return this.bucket != null || this.prefix != null || this.bucketItem || this.directory;
        return this.bucketItem || this.directory;
    }

    @Override
    public String getParentPath() {
        return this.parentPath;
    }

    @Override
    public String getPermissions() {
        return "-";
    }

    @Override
    public void setPermissions(String permissions) {

    }

    @Override
    public String getModifyTime() {
//        Instant instant = null;
//        if (this.lastModified != null) {
//            instant = this.lastModified;
//        } else if (this.s3Object != null) {
//            instant = this.s3Object.lastModified();
//        }
//        if (instant != null) {
//            Date date = new Date(instant.toEpochMilli());
//            return DateHelper.formatDateTime(date);
//        }
//        return "-";
        if (this.lastModified == null) {
            return "-";
        }
        Date date = new Date(this.lastModified.toEpochMilli());
        return DateHelper.formatDateTime(date);
    }

    @Override
    public void setModifyTime(String modifyTime) {
        Date date = DateHelper.parseDateTime(modifyTime);
        if (date != null) {
            this.lastModified = date.toInstant();
        }
    }

    @Override
    public void copy(ShellFile file) {
//        if (t1 instanceof ShellS3File file) {
//            if (file.prefix != null) {
//                this.prefix = file.prefix;
//            }
//            if (file.bucket != null) {
//                this.bucket = file.bucket;
//            }
//            if (file.s3Object != null) {
//                this.s3Object = file.s3Object;
//            }
//            if (file.bucketName != null) {
//                this.bucketName = file.bucketName;
//            }
//            if (file.lastModified != null) {
//                this.lastModified = file.lastModified;
//            }
//            if (file.fileSize != null) {
//                this.fileSize = file.fileSize;
//            }
//            this.directory = file.directory;
//            this.bucketItem = file.bucketItem;
//            this.fileName = file.fileName;
//            this.parentPath = file.parentPath;
//        }
        if (file instanceof ShellS3File s3File) {
            this.fileName = s3File.fileName;
            this.parentPath = s3File.parentPath;
            this.directory = s3File.directory;
            this.bucketItem = s3File.bucketItem;
            this.bucketName = s3File.bucketName;
            this.lastModified = s3File.lastModified;
            this.fileSize = s3File.fileSize;
        }
    }

    @Override
    public String getFilePath() {
//        if (this.bucket != null || this.bucketItem) {
//            return ShellFile.super.getFilePath();
//        }
//        String fPath = FileNameUtil.concat("/", this.bucketName);
//        fPath = FileNameUtil.concat(fPath, this.getParentPath());
//        fPath = FileNameUtil.concat(fPath, this.getFileName());
//        return fPath;
        if (this.bucketItem) {
            return ShellFile.super.getFilePath();
        }
        String filePath = FileNameUtil.concat("/", this.bucketName);
        filePath = FileNameUtil.concat(filePath, this.getParentPath());
        return FileNameUtil.concat(filePath, this.getFileName());
    }

    /**
     * 获取文件key
     *
     * @return 文件key
     */
    public String getFileKey() {
        return ShellS3Util.parseFileKey(ShellFile.super.getFilePath());
    }

    /**
     * 获取桶名称
     *
     * @return 桶名称
     */
    public String getBucketName() {
        return this.bucketName;
    }

    /**
     * 设置桶名称
     *
     * @param bucketName 桶名称
     */
    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    @Override
    public void destroy() {
        this.parentPath = null;
        this.directory = false;
        this.bucketItem = false;
        this.fileSize = null;
        this.fileName = null;
//        this.prefix = null;
//        this.bucket = null;
//        this.s3Object = null;
        this.bucketName = null;
        this.lastModified = null;
    }
}
