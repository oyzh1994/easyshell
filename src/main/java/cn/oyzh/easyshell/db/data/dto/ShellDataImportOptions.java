package cn.oyzh.easyshell.db.data.dto;

/**
 * 数据导入参数
 * <p>
 * 对应旧导入页面“第三步”收集的参数，由 Provider 适配器回填到各自的导入处理器。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDataImportOptions {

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
     * 标签属性作为表字段
     */
    private boolean attrToColumn;

    /**
     * 导入模式
     */
    private String importMode;

    /**
     * 字段索引
     */
    private int columnIndex;

    /**
     * 数据起始索引
     */
    private int dataRowStarts;

    /**
     * 行标签
     */
    private String recordLabel;

    /**
     * 遇到错误时继续
     */
    private boolean continueWithErrors;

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

    public boolean isAttrToColumn() {
        return attrToColumn;
    }

    public void setAttrToColumn(boolean attrToColumn) {
        this.attrToColumn = attrToColumn;
    }

    public String getImportMode() {
        return importMode;
    }

    public void setImportMode(String importMode) {
        this.importMode = importMode;
    }

    public int getColumnIndex() {
        return columnIndex;
    }

    public void setColumnIndex(int columnIndex) {
        this.columnIndex = columnIndex;
    }

    public int getDataRowStarts() {
        return dataRowStarts;
    }

    public void setDataRowStarts(int dataRowStarts) {
        this.dataRowStarts = dataRowStarts;
    }

    public String getRecordLabel() {
        return recordLabel;
    }

    public void setRecordLabel(String recordLabel) {
        this.recordLabel = recordLabel;
    }

    public boolean isContinueWithErrors() {
        return continueWithErrors;
    }

    public void setContinueWithErrors(boolean continueWithErrors) {
        this.continueWithErrors = continueWithErrors;
    }
}
