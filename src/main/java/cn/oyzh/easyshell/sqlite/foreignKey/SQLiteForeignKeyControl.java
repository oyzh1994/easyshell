package cn.oyzh.easyshell.sqlite.foreignKey;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.fx.db.table.ShellDBFieldTextFiled;
import cn.oyzh.easyshell.fx.db.table.ShellDBTableComboBox;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import javafx.scene.control.ComboBox;

import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.param.DBColumnSelectParam;

/**
 * SQLite 外键设计组件。
 *
 * @since 2026-11-02
 */
public class SQLiteForeignKeyControl extends SQLiteForeignKey {

    private List<? extends SQLiteColumn> columnList;

    private List<? extends SQLiteColumn> referencedColumnList;

    private ShellSqliteClient dbClient;

    private ShellDBFieldTextFiled columnControl;

    private ShellDBTableComboBox referencedTableControl;

    private ShellDBFieldTextFiled referencedColumnControl;

    public void setColumnList(List<? extends SQLiteColumn> columnList) {
        this.columnList = columnList;
        if (this.columnControl != null) {
            this.columnControl.setColumns(columnList);
        }
    }

    public void setDbClient(ShellSqliteClient dbClient) {
        this.dbClient = dbClient;
        if (this.referencedTableControl != null) {
            this.referencedTableControl.init(this.getReferencedTable(), dbClient);
        }
        this.refreshReferencedColumns();
    }

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBForeignKeyControlHelper.nameControl(this, true);
    }

    public ShellDBFieldTextFiled getColumnControl() {
        if (this.columnList == null) {
            this.columnList = new ArrayList<>();
        }
        ShellDBFieldTextFiled field = new ShellDBFieldTextFiled(
                this.columnList, this.getColumns());
        this.columnControl = field;
        field.setFlexWidth("100% - 12");
        field.addTextChangeListener((observable, oldValue, newValue) -> {
            this.setColumns(field.getSelectedColumns());
            this.setChanged(true);
        });
        TableViewUtil.rowOnCtrlS(field);
        TableViewUtil.selectRowOnMouseClicked(field);
        return field;
    }

    public ShellDBTableComboBox getReferencedTableControl() {
        ShellDBTableComboBox comboBox = new ShellDBTableComboBox();
        this.referencedTableControl = comboBox;
        comboBox.init(this.getReferencedTable(), this.dbClient);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            this.setReferencedTable(newValue);
            this.setChanged(true);
        });
        this.referencedTableProperty().addListener((observable, oldValue, newValue) ->
                this.refreshReferencedColumns());
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    public ShellDBFieldTextFiled getReferencedColumnControl() {
        this.referencedColumnList = this.loadReferencedColumns();
        ShellDBFieldTextFiled field = new ShellDBFieldTextFiled(
                this.referencedColumnList, this.getReferencedColumns());
        this.referencedColumnControl = field;
        field.setFlexWidth("100% - 12");
        field.addTextChangeListener((observable, oldValue, newValue) -> {
            this.setReferencedColumns(field.getSelectedColumns());
            this.setChanged(true);
        });
        TableViewUtil.rowOnCtrlS(field);
        TableViewUtil.selectRowOnMouseClicked(field);
        return field;
    }

    private List<? extends SQLiteColumn> loadReferencedColumns() {
        if (this.dbClient == null || StringUtil.isBlank(this.getReferencedTable())) {
            return new ArrayList<>();
        }
        return this.dbClient.selectColumns(new DBColumnSelectParam(null, null, this.getReferencedTable()));
    }

    private void refreshReferencedColumns() {
        this.referencedColumnList = this.loadReferencedColumns();
        if (this.referencedColumnControl != null) {
            this.referencedColumnControl.setColumns(this.referencedColumnList);
            this.referencedColumnControl.setSelectedColumns(this.getReferencedColumns());
        }
    }

    /**
     * 创建删除策略选择控件
     *
     * @return 删除策略选择控件
     */
    public ComboBox<String> getDeletePolicyControl() {
        return ShellDBForeignKeyControlHelper.deletePolicyControl(this);
    }

    /**
     * 创建更新策略选择控件
     *
     * @return 更新策略选择控件
     */
    public ComboBox<String> getUpdatePolicyControl() {
        return ShellDBForeignKeyControlHelper.updatePolicyControl(this);
    }

    /**
     * 将外键转换为外键编辑控件
     *
     * @param foreignKey 外键
     * @return 外键编辑控件
     */
    public static SQLiteForeignKeyControl of(SQLiteForeignKey foreignKey) {
        return ShellDBForeignKeyControlHelper.of(foreignKey, SQLiteForeignKeyControl::new);
    }

    /**
     * 将外键列表转换为外键编辑控件列表
     *
     * @param foreignKeys 外键列表
     * @return 外键编辑控件列表
     */
    public static List<SQLiteForeignKeyControl> of(List<SQLiteForeignKey> foreignKeys) {
        return ShellDBForeignKeyControlHelper.of(foreignKeys, SQLiteForeignKeyControl::new);
    }
}
