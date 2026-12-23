package cn.oyzh.easyshell.data.h2.dto;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.fx.plus.gui.text.field.ChooseFileTextField;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

import java.io.File;
import java.util.List;

/**
 * H2 数据导入文件。
 *
 * @since 2026-11-03
 */
public class H2DataImportFile {

    private ShellH2Client client;

    private ObjectProperty<File> fileProperty;

    private String targetTableName;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellH2Client client) {
        this.client = client;
    }

    /**
     * 获取文件属性
     *
     * @return 处理结果
     */
    public ObjectProperty<File> fileProperty() {
        if (this.fileProperty == null) {
            this.fileProperty = new SimpleObjectProperty<>();
        }
        return this.fileProperty;
    }

    /**
     * 获取文件
     *
     * @return 获取到的文件
     */
    public File getFile() {
        return this.fileProperty == null ? null : this.fileProperty.get();
    }

    /**
     * 获取文件路径
     *
     * @return 获取到的文件路径
     */
    public String getFilePath() {
        File file = this.getFile();
        return file == null ? null : file.getPath();
    }

    /**
     * 获取文件名称
     *
     * @return 获取到的文件名称
     */
    public String getFileName() {
        File file = this.getFile();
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
     * @return 获取到的文件路径控件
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
     * @return 获取到的目标表控件
     */
    public FXComboBox<String> getTargetTableControl() {
        FXComboBox<String> comboBox = new FXComboBox<>();
        List<H2Table> tables = this.client == null ? List.of() : this.client.selectTables(null, this.client.schema());
        for (H2Table table : tables) {
            comboBox.addItem(table.getName());
        }
        comboBox.selectFirstIfNull(this.getTargetTableName());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setTargetTableName(newValue));
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取表名称
     *
     * @return 获取到的表名称
     */
    public String getTableName() {
        String fileName = this.getFileName();
        if (StringUtil.isBlank(fileName)) {
            return fileName;
        }
        int index = fileName.lastIndexOf('.');
        return index > 0 ? fileName.substring(0, index) : fileName;
    }

    /**
     * 获取目标表名称
     *
     * @return 获取到的目标表名称
     */
    public String getTargetTableName() {
        return StringUtil.isBlank(this.targetTableName) ? this.getTableName() : this.targetTableName;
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
