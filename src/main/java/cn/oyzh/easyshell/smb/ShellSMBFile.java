package cn.oyzh.easyshell.smb;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileUtil;
import com.hierynomus.msfscc.FileAttributes;
import com.hierynomus.msfscc.fileinformation.FileAllInformation;
import com.hierynomus.msfscc.fileinformation.FileIdBothDirectoryInformation;
import cn.oyzh.common.file.FileNameUtil;

import java.util.Date;

/**
 * smb文件
 *
 * @author oyzh
 * @since 2025-07-23
 */
public class ShellSMBFile implements ShellFile {

    /**
     * 文件名称
     */
    private String fileName;

    /**
     * 父路径
     */
    private String parentPath;

    /**
     * 文件属性
     */
    private FileAllInformation allInformation;

    /**
     * 文件属性
     */
    private FileIdBothDirectoryInformation information;

    /**
     * 最后修改时间
     */
    private Date lastModified;

    /**
     * 文件大小
     */
    private Long fileSize;

    /**
     * 构造smb文件
     *
     * @param parentPath  父路径
     * @param information 文件属性
     */
    public ShellSMBFile(String parentPath, FileIdBothDirectoryInformation information) {
        this.information = information;
        this.parentPath = parentPath;
    }

    /**
     * 构造smb文件
     *
     * @param filePath    文件路径
     * @param information 文件属性
     */
    public ShellSMBFile(String filePath, FileAllInformation information) {
        this.allInformation = information;
        this.fileName = FileNameUtil.name(filePath);
        this.parentPath = FileNameUtil.parent(filePath);
    }

    /**
     * 文件属性
     *
     * @return 属性
     */
    private long attrs() {
        long attrs;
        if (this.allInformation != null) {
            attrs = this.allInformation.getBasicInformation().getFileAttributes();
        } else {
            attrs = this.information.getFileAttributes();
        }
        return attrs;
    }

    @Override
    public boolean isFile() {
        return !this.isDirectory() && !this.isLink();
    }

    @Override
    public boolean isLink() {
        long val = this.attrs() & FileAttributes.FILE_ATTRIBUTE_REPARSE_POINT.getValue();
        if (val == 0) {
            return false;
        }
        long easize;
        if (this.allInformation != null) {
            easize = this.allInformation.getEaInformation().getEaSize();
        } else {
            easize = this.information.getEaSize();
        }
        return (easize & 0xA0000000L) == 0xA0000000L;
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
        if (this.fileSize != null) {
            return this.fileSize;
        }
        // 旧实现返回分配大小（getAllocationSize），小文件会被向上取整到 4096，
        // 与其它文件协议客户端的「实际字节数」语义不一致，改用文件结束位置。
        // return this.allInformation.getStandardInformation().getAllocationSize();
        // return this.information.getAllocationSize();
        if (this.allInformation != null) {
            return this.allInformation.getStandardInformation().getEndOfFile();
        }
        return this.information.getEndOfFile();
    }

    @Override
    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    @Override
    public String getFileName() {
        if (this.fileName != null) {
            return this.fileName;
        }
        if (this.allInformation != null) {
            return this.allInformation.getNameInformation();
        }
        return this.information.getFileName();
    }

    @Override
    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public boolean isDirectory() {
        long val = this.attrs() & FileAttributes.FILE_ATTRIBUTE_DIRECTORY.getValue();
        return val != 0;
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
        Date date;
        if (this.lastModified != null) {
            date = this.lastModified;
        } else if (this.allInformation != null) {
            date = this.allInformation.getBasicInformation().getChangeTime().toDate();
        } else {
            date = this.information.getChangeTime().toDate();
        }
        return DateHelper.formatDateTime(date);
    }

    @Override
    public void setModifyTime(String modifyTime) {
        this.lastModified = DateHelper.parseDateTime(modifyTime);
    }

    /**
     * 获取添加时间
     *
     * @return 添加时间
     */
    public String getAddTime() {
        Date date;
        if (this.allInformation != null) {
            date = this.allInformation.getBasicInformation().getCreationTime().toDate();
        } else {
            date = this.information.getCreationTime().toDate();
        }
        return DateHelper.formatDateTime(date);
    }

    @Override
    public void copy(ShellFile t1) {
        if (t1 instanceof ShellSMBFile file) {
            if (file.fileSize != null) {
                this.fileSize = file.fileSize;
            }
            if (file.lastModified != null) {
                this.lastModified = file.lastModified;
            }
            this.fileName = file.fileName;
            this.parentPath = file.parentPath;
        }
    }

    @Override
    public void destroy() {
        this.fileName = null;
        this.fileSize = null;
        this.parentPath = null;
        this.information = null;
        this.lastModified = null;
        this.allInformation = null;
    }
}
