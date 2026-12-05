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
     * 判断是否为AttrTo列
     *
     * @return 是否满足条件
     */
    public boolean isAttrToColumn() {
        return attrToColumn;
    }

    /**
     * 设置AttrTo列
     *
     * @param attrToColumn attrTo列
     */
    public void setAttrToColumn(boolean attrToColumn) {
        this.attrToColumn = attrToColumn;
    }

    /**
     * 获取Import模式
     *
     * @return 获取到的Import模式
     */
    public String getImportMode() {
        return importMode;
    }

    /**
     * 设置Import模式
     *
     * @param importMode import模式
     */
    public void setImportMode(String importMode) {
        this.importMode = importMode;
    }

    /**
     * 获取列索引
     *
     * @return 获取到的列索引
     */
    public int getColumnIndex() {
        return columnIndex;
    }

    /**
     * 设置列索引
     *
     * @param columnIndex 列索引
     */
    public void setColumnIndex(int columnIndex) {
        this.columnIndex = columnIndex;
    }

    /**
     * 获取数据行Starts
     *
     * @return 获取到的数据行Starts
     */
    public int getDataRowStarts() {
        return dataRowStarts;
    }

    /**
     * 设置数据行Starts
     *
     * @param dataRowStarts 数据行Starts
     */
    public void setDataRowStarts(int dataRowStarts) {
        this.dataRowStarts = dataRowStarts;
    }

    /**
     * 获取记录Label
     *
     * @return 获取到的记录Label
     */
    public String getRecordLabel() {
        return recordLabel;
    }

    /**
     * 设置记录Label
     *
     * @param recordLabel 记录Label
     */
    public void setRecordLabel(String recordLabel) {
        this.recordLabel = recordLabel;
    }

    /**
     * 判断是否为Continue错误
     *
     * @return 是否满足条件
     */
    public boolean isContinueWithErrors() {
        return continueWithErrors;
    }

    /**
     * 设置Continue错误
     *
     * @param continueWithErrors continue错误
     */
    public void setContinueWithErrors(boolean continueWithErrors) {
        this.continueWithErrors = continueWithErrors;
    }
}
