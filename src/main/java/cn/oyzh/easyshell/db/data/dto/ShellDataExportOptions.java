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

    /**
     * 获取文件类型
     *
     * @return 获取到的文件类型
     */
    public String getFileType() {
        return fileType;
    }

    /**
     * 设置文件类型
     *
     * @param fileType 文件类型
     */
    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    /**
     * 获取日期格式
     *
     * @return 获取到的日期格式
     */
    public String getDateFormat() {
        return dateFormat;
    }

    /**
     * 设置日期格式
     *
     * @param dateFormat 日期格式
     */
    public void setDateFormat(String dateFormat) {
        this.dateFormat = dateFormat;
    }

    /**
     * 获取记录分隔符
     *
     * @return 获取到的记录分隔符
     */
    public String getRecordSeparator() {
        return recordSeparator;
    }

    /**
     * 设置记录分隔符
     *
     * @param recordSeparator 记录分隔符
     */
    public void setRecordSeparator(String recordSeparator) {
        this.recordSeparator = recordSeparator;
    }

    /**
     * 获取字段分隔符
     *
     * @return 获取到的字段分隔符
     */
    public String getFieldSeparator() {
        return fieldSeparator;
    }

    /**
     * 设置字段分隔符
     *
     * @param fieldSeparator 字段分隔符
     */
    public void setFieldSeparator(String fieldSeparator) {
        this.fieldSeparator = fieldSeparator;
    }

    /**
     * 获取TxtIdentifier
     *
     * @return 获取到的TxtIdentifier
     */
    public String getTxtIdentifier() {
        return txtIdentifier;
    }

    /**
     * 设置TxtIdentifier
     *
     * @param txtIdentifier txtIdentifier
     */
    public void setTxtIdentifier(String txtIdentifier) {
        this.txtIdentifier = txtIdentifier;
    }

    /**
     * 判断是否为IncludeTitle
     *
     * @return 是否满足条件
     */
    public boolean isIncludeTitle() {
        return includeTitle;
    }

    /**
     * 设置IncludeTitle
     *
     * @param includeTitle includeTitle
     */
    public void setIncludeTitle(boolean includeTitle) {
        this.includeTitle = includeTitle;
    }

    /**
     * 判断是否为字段ToAttr
     *
     * @return 是否满足条件
     */
    public boolean isFieldToAttr() {
        return fieldToAttr;
    }

    /**
     * 设置字段ToAttr
     *
     * @param fieldToAttr 字段ToAttr
     */
    public void setFieldToAttr(boolean fieldToAttr) {
        this.fieldToAttr = fieldToAttr;
    }

    /**
     * 判断是否为Early版本
     *
     * @return 是否满足条件
     */
    public boolean isEarlyVersion() {
        return earlyVersion;
    }

    /**
     * 设置Early版本
     *
     * @param earlyVersion early版本
     */
    public void setEarlyVersion(boolean earlyVersion) {
        this.earlyVersion = earlyVersion;
    }

    /**
     * 判断是否为Continue错误
     *
     * @return 是否满足条件
     */
    public boolean isContinueWithError() {
        return continueWithError;
    }

    /**
     * 设置Continue错误
     *
     * @param continueWithError continue错误
     */
    public void setContinueWithError(boolean continueWithError) {
        this.continueWithError = continueWithError;
    }
}
