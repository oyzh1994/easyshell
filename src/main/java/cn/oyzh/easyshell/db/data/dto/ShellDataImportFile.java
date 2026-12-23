package cn.oyzh.easyshell.db.data.dto;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.fx.plus.gui.text.field.ChooseFileTextField;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.io.File;

/**
 * 数据导入文件对象
 * <p>
 * 由旧 Provider 专用导入文件对象（ShellMysqlDataImportFile 等）合并而来，
 * 目标表/集合下拉框由 {@link ShellDataAdapter} 提供。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDataImportFile {

    /**
     * Provider适配器
     */
    private ShellDataAdapter adapter;

    /**
     * 数据库客户端
     */
    private Object client;

    /**
     * 作用域名称
     * <p>
     * 库型数据库为库名，模式型数据库为模式名，PostgreSQL 为「库.模式」组合。
     */
    private String scope;

    /**
     * 目标对象名称
     */
    private String targetTableName;

    /**
     * 文件属性
     */
    private ObjectProperty<File> fileProperty;

    /**
     * 获取适配器
     *
     * @return 适配器
     */
    public ShellDataAdapter getAdapter() {
        return adapter;
    }

    /**
     * 设置适配器
     *
     * @param adapter 适配器
     */
    public void setAdapter(ShellDataAdapter adapter) {
        this.adapter = adapter;
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public Object getClient() {
        return client;
    }

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(Object client) {
        this.client = client;
    }

    /**
     * 设置作用域名称
     *
     * @param scope 作用域名称
     */
    public void setScope(String scope) {
        this.scope = scope;
    }

    /**
     * 获取作用域名称
     *
     * @return 作用域名称
     */
    public String getScope() {
        return this.scope;
    }

    /**
     * 获取文件属性
     *
     * @return 文件属性
     */
    public ObjectProperty<File> fileProperty() {
        if (fileProperty == null) {
            this.fileProperty = new SimpleObjectProperty<>();
        }
        return this.fileProperty;
    }

    /**
     * 获取文件
     *
     * @return 文件
     */
    public File getFile() {
        return fileProperty == null ? null : fileProperty.get();
    }

    /**
     * 获取文件路径
     *
     * @return 文件路径
     */
    public String getFilePath() {
        File file = getFile();
        return file == null ? null : file.getPath();
    }

    /**
     * 获取文件名
     *
     * @return 文件名
     */
    public String getFileName() {
        File file = getFile();
        return file == null ? null : file.getName();
    }

    /**
     * 设置文件
     *
     * @param file 文件
     */
    public void setFile(File file) {
        this.fileProperty().set(file);
    }

    /**
     * 获取文件路径控件
     *
     * @return 文件路径控件
     */
    public ChooseFileTextField getFilePathControl() {
        ChooseFileTextField textField = new ChooseFileTextField();
        textField.setText(this.getFilePath());
        textField.setOnSelectedFile(this::setFile);
        this.fileProperty().addListener((observable, oldValue, newValue) -> textField.setText(newValue.getPath()));
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 获取目标表控件
     *
     * @return 目标表控件
     */
    public FXComboBox<String> getTargetTableControl() {
        FXComboBox<String> comboBox = this.adapter.createObjectComboBox(this.client, this.scope, this.getTableName());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setTargetTableName(newValue));
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String getTableName() {
        String fileName = this.getFileName();
        if (StringUtil.isBlank(fileName)) {
            return fileName;
        }
        if (!fileName.contains(".")) {
            return fileName;
        }
        return fileName.substring(0, fileName.lastIndexOf("."));
    }

    /**
     * 获取目标表名称
     *
     * @return 目标表名称
     */
    public String getTargetTableName() {
        if (this.targetTableName == null) {
            return this.getTableName();
        }
        return this.targetTableName;
    }

    /**
     * 设置目标表名称
     *
     * @param targetTableName 目标表名称
     */
    public void setTargetTableName(String targetTableName) {
        this.targetTableName = targetTableName;
    }
}
