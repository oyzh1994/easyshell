package cn.oyzh.easyshell.data.sqlite.dto;

import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.plus.gui.text.field.SaveFileTextField;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * SQLite 数据导出表。
 *
 * @since 2025-11-06
 */
public class SQLiteDataExportTable implements DBName {

    private String name;

    private List<Map<String, Object>> records;

    private List<SQLiteDataExportColumn> columns;

    private StringProperty filePathProperty;

    private BooleanProperty selectedProperty;

    private ObjectProperty<FileExtensionFilter> extensionProperty;

    /**
     * 获取selected属性
     *
     * @return 处理结果
     */
    public BooleanProperty selectedProperty() {
        if (this.selectedProperty == null) {
            this.selectedProperty = new SimpleBooleanProperty(false);
            this.selectedProperty.addListener((observable, oldValue, newValue) -> {
                if (Boolean.TRUE.equals(newValue) && this.getFilePath() == null) {
                    this.updateFilePath();
                }
            });
        }
        return this.selectedProperty;
    }

    /**
     * 判断是否为Selected
     *
     * @return 是否满足条件
     */
    public boolean isSelected() {
        return this.selectedProperty != null && this.selectedProperty.get();
    }

    /**
     * 设置Selected
     *
     * @param selected 参数
     */
    public void setSelected(boolean selected) {
        this.selectedProperty().set(selected);
    }

    /**
     * 获取Selected控件
     *
     * @return 获取到的Selected控件
     */
    public FXCheckBox getSelectedControl() {
        FXCheckBox checkBox = new FXCheckBox();
        checkBox.setSelected(this.isSelected());
        AtomicBoolean ignoreChanged = new AtomicBoolean(false);
        checkBox.selectedChanged((observable, oldValue, newValue) -> {
            ignoreChanged.set(true);
            this.setSelected(Boolean.TRUE.equals(newValue));
            ignoreChanged.set(false);
        });
        this.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (!ignoreChanged.get()) {
                checkBox.setSelected(Boolean.TRUE.equals(newValue));
            }
        });
        TableViewUtil.selectRowOnMouseClicked(checkBox);
        return checkBox;
    }

    /**
     * 获取文件路径属性
     *
     * @return 结果字符串
     */
    public StringProperty filePathProperty() {
        if (this.filePathProperty == null) {
            this.filePathProperty = new SimpleStringProperty();
        }
        return this.filePathProperty;
    }

    /**
     * 获取文件路径
     *
     * @return 获取到的文件路径
     */
    public String getFilePath() {
        return this.filePathProperty == null ? null : this.filePathProperty.get();
    }

    /**
     * 设置文件路径
     *
     * @param filePath 文件路径
     */
    public void setFilePath(String filePath) {
        this.filePathProperty().set(filePath);
    }

    /**
     * 获取文件路径控件
     *
     * @return 获取到的文件路径控件
     */
    public SaveFileTextField getFilePathControl() {
        SaveFileTextField textField = new SaveFileTextField();
        textField.setText(this.getFilePath());
        textField.setExtension(this.getExtension());
        textField.setInitFileName(this.fileName());
        textField.setOnSelectedFile(file -> {
            textField.setText(file.getPath());
            textField.setInitFileName(file.getName());
            this.setFilePath(file.getPath());
        });
        this.filePathProperty().addListener((observable, oldValue, newValue) -> textField.setText(newValue));
        this.extensionProperty().addListener(observable -> {
            textField.setExtension(this.getExtension());
            textField.setInitFileName(this.fileName());
            this.updateFilePath();
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 获取extension属性
     *
     * @return 处理结果
     */
    public ObjectProperty<FileExtensionFilter> extensionProperty() {
        if (this.extensionProperty == null) {
            this.extensionProperty = new SimpleObjectProperty<>();
            this.extensionProperty.addListener((observable) -> this.updateFilePath());
        }
        return this.extensionProperty;
    }

    /**
     * 获取Extension
     *
     * @return 获取到的Extension
     */
    public FileExtensionFilter getExtension() {
        return this.extensionProperty == null ? null : this.extensionProperty.get();
    }

    /**
     * 设置Extension
     *
     * @param extension 参数
     */
    public void setExtension(FileExtensionFilter extension) {
        this.extensionProperty().set(extension);
    }

    /**
     * 获取文件名称
     *
     * @return 结果字符串
     */
    private String fileName() {
        if (this.getExtension() != null) {
            return this.name + this.getExtension().getExtension().substring(1);
        }
        return this.name;
    }

    /**
     * 执行columns处理
     *
     * @param columns 参数
     */
    public void columns(List<? extends SQLiteColumn> columns) {
        this.columns = new ArrayList<>();
        for (SQLiteColumn column : columns) {
            SQLiteDataExportColumn exportColumn = new SQLiteDataExportColumn();
            exportColumn.setName(column.getName());
            exportColumn.setType(column.getType());
            exportColumn.setSize(column.getSize());
            exportColumn.setNullable(column.isNullable());
            exportColumn.setPrimaryKey(column.isPrimaryKey());
            exportColumn.setAutoIncrement(column.isAutoIncrement());
            exportColumn.setDefaultValue(column.getDefaultValue());
            exportColumn.setHidden(column.isHidden());
            exportColumn.setUnique(column.isUnique());
            exportColumn.setCollate(column.getCollate());
            exportColumn.setCheck(column.getCheck());
            exportColumn.setGeneratedExpression(column.getGeneratedExpression());
            exportColumn.setGeneratedStorage(column.getGeneratedStorage());
            this.columns.add(exportColumn);
        }
    }

    /**
     * 获取Columns
     *
     * @return 获取到的Columns
     */
    public List<SQLiteDataExportColumn> getColumns() {
        return this.columns == null ? List.of() : this.columns;
    }

    /**
     * 获取selectedColumns
     *
     * @return 结果集合
     */
    public List<SQLiteColumn> selectedColumns() {
        List<SQLiteColumn> selected = new ArrayList<>();
        for (SQLiteDataExportColumn column : this.getColumns()) {
            if (column.isSelected()) {
                selected.add(column);
            }
        }
        return selected;
    }

    /**
     * 获取selected列Names
     *
     * @return 结果字符串
     */
    public List<String> selectedColumnNames() {
        return this.selectedColumns().stream().map(SQLiteColumn::getName).toList();
    }

    /**
     * 判断是否包含Columns
     *
     * @return 是否满足条件
     */
    public boolean hasColumns() {
        return !this.getColumns().isEmpty();
    }

    /**
     * 更新文件路径
     */
    private void updateFilePath() {
        if (this.isSelected() || this.getFilePath() != null) {
            this.setFilePath(FXChooserHelper.getDesktopDirectory() + File.separator + this.fileName());
        }
    }

    /**
     * 获取Records
     *
     * @return 获取到的Records
     */
    public List<Map<String, Object>> getRecords() {
        return this.records;
    }

    /**
     * 设置Records
     *
     * @param records 参数
     */
    public void setRecords(List<Map<String, Object>> records) {
        this.records = records;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public void setName(String name) {
        this.name = name;
    }
}
