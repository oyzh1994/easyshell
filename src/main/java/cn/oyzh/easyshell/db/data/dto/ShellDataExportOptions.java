package cn.oyzh.easyshell.db.data.dto;

/**
 * 数据导出参数
 * <p>
 * 对应旧导出页面“第四步”收集的参数，由 Provider 适配器回填到各自的导出处理器。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDataExportOptions {

    /**
     * 文件类型
     */
    private String fileType;

    /**
     * 日期格式
     */
    private String dateFormat;

    /**
     * 记录分隔符
     */
    private String recordSeparator;

    /**
     * 字段分隔符
     */
    private String fieldSeparator;

    /**
     * 文本识别符
     */
    private String txtIdentifier;

    /**
     * 包含列标题
     */
    private boolean includeTitle;

    /**
     * 字段作为属性
     */
    private boolean fieldToAttr;

    /**
     * 早期版本
     */
    private boolean earlyVersion;

    /**
     * 遇到错误时继续
     */
    private boolean continueWithError;

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public String getDateFormat() {
        return dateFormat;
    }

    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    public String getRecordSeparator() {
        return recordSeparator;
    }

    public void setRecordSeparator(String recordSeparator) {
        this.recordSeparator = recordSeparator;
    }

    public String getFieldSeparator() {
        return fieldSeparator;
    }

    public void setFieldSeparator(String fieldSeparator) {
        this.fieldSeparator = fieldSeparator;
    }

    public String getTxtIdentifier() {
        return txtIdentifier;
    }

    public void setTxtIdentifier(String txtIdentifier) {
        this.txtIdentifier = txtIdentifier;
    }

    public boolean isIncludeTitle() {
        return includeTitle;
    }

    public void setIncludeTitle(boolean includeTitle) {
        this.includeTitle = includeTitle;
    }

    public boolean isFieldToAttr() {
        return fieldToAttr;
    }

    public void setFieldToAttr(boolean fieldToAttr) {
        this.fieldToAttr = fieldToAttr;
    }

    public boolean isEarlyVersion() {
        return earlyVersion;
    }

    public void setEarlyVersion(boolean earlyVersion) {
        this.earlyVersion = earlyVersion;
    }

    public boolean isContinueWithError() {
        return continueWithError;
    }

    public void setContinueWithError(boolean continueWithError) {
        this.continueWithError = continueWithError;
    }
}
