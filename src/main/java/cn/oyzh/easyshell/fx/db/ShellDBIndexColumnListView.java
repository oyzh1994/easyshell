package cn.oyzh.easyshell.fx.db;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.list.FXListView;
import cn.oyzh.fx.plus.util.ListViewUtil;
import javafx.geometry.Insets;
import javafx.scene.layout.HBox;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 数据库索引字段选择框
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBIndexColumnListView extends FXListView<FXHBox> {

    /**
     * 字段名称列表
     */
    private List<String> columnNames;

    /**
     * 是否支持前缀长度（MySQL/MariaDB 特性）
     */
    private boolean supportSubPart;

    /**
     * 构造数据库索引字段选择框
     */
    public ShellDBIndexColumnListView() {

    }

    /**
     * 初始化索引字段选择框
     *
     * @param dbIndex    索引
     * @param columnList 字段列表
     */
    public void init(DBIndex dbIndex, List<? extends DBColumn> columnList) {
        this.clearItems();
        List<? extends DBColumn> columns = columnList == null ? new ArrayList<>() : columnList;
        this.columnNames = columns.parallelStream().map(DBColumn::getName).collect(Collectors.toList());
        this.supportSubPart = CollectionUtil.isNotEmpty(columns) && this.supportSubPart(columns.getFirst().getDialect());
        if (CollectionUtil.isNotEmpty(dbIndex.getColumns())) {
            for (DBIndexColumn column : dbIndex.getColumns()) {
                this.addColumn(column);
            }
        }
    }

    /**
     * 是否支持前缀长度
     *
     * @return 是否支持
     */
    public boolean supportSubPart() {
        return this.supportSubPart;
    }

    /**
     * 指定方言是否支持前缀长度
     *
     * @param dialect 方言
     * @return 是否支持
     */
    private boolean supportSubPart(DBDialect dialect) {
        return dialect == DBDialect.MYSQL || dialect == DBDialect.MARIADB;
    }

    /**
     * 新增索引字段
     *
     * @param column 索引字段
     */
    public void addColumn(DBIndexColumn column) {
        FXComboBox<String> comboBox = new FXComboBox<>();
        comboBox.setRealHeight(25);
        comboBox.setItem(this.columnNames);
        comboBox.addClass("popover-item");
        if (StringUtil.isNotBlank(column.getColumnName())) {
            comboBox.select(column.getColumnName());
        } else {
            comboBox.selectFirst();
        }

        FXHBox hBox;
        if (this.supportSubPart) {
            comboBox.setRealWidth(150);
            NumberTextField textField = new NumberTextField();
            textField.setMinVal(0);
            textField.setRealHeight(25);
            textField.setRealWidth(145);
            textField.addClass("popover-item");
            if (column.getSubPart() != null && column.getSubPart() > 0) {
                textField.setValue(column.getSubPart());
            }
            hBox = new FXHBox(comboBox, textField);
            HBox.setMargin(textField, new Insets(0, 0, 0, 5));
            ListViewUtil.selectRowOnMouseClicked(comboBox, hBox);
            ListViewUtil.selectRowOnMouseClicked(textField, hBox);
        } else {
            comboBox.setRealWidth(300);
            hBox = new FXHBox(comboBox);
            ListViewUtil.selectRowOnMouseClicked(comboBox, hBox);
        }
        this.addItem(hBox);
    }

    /**
     * 获取已选中的索引字段列表
     *
     * @return 已选中的索引字段列表
     */
    public List<DBIndexColumn> getColumns() {
        List<DBIndexColumn> list = new ArrayList<>();
        for (FXHBox item : this.getItems()) {
            FXComboBox<String> comboBox = (FXComboBox) item.getChild(0);
            Integer subPart = null;
            if (this.supportSubPart) {
                NumberTextField textField = (NumberTextField) item.getChild(1);
                subPart = textField.getIntValue();
            }
            list.add(new DBIndexColumn(comboBox.getValue(), subPart));
        }
        return list;
    }
}
