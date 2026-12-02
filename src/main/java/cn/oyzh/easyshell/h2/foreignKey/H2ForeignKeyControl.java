package cn.oyzh.easyshell.h2.foreignKey;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.fx.h2.table.ShellH2IndexFieldTextFiled;
import cn.oyzh.easyshell.fx.h2.table.ShellH2TableComboBox;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.column.H2Column;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import javafx.scene.control.ComboBox;

import java.util.ArrayList;
import java.util.List;

/**
 * H2 外键设计组件。
 *
 * @since 2026-11-02
 */
public class H2ForeignKeyControl extends H2ForeignKey {

    private List<? extends H2Column> columnList;

    private List<? extends H2Column> referencedColumnList;

    private ShellH2Client dbClient;

    private ShellH2IndexFieldTextFiled columnControl;

    private ShellH2TableComboBox referencedTableControl;

    private ShellH2IndexFieldTextFiled referencedColumnControl;

    public void setColumnList(List<? extends H2Column> columnList) {
        this.columnList = columnList;
        if (this.columnControl != null) {
            this.columnControl.setColumnList(columnList);
        }
    }

    public void setDbClient(ShellH2Client dbClient) {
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

    public ShellH2IndexFieldTextFiled getColumnControl() {
        if (this.columnList == null) {
            this.columnList = new ArrayList<>();
        }
        ShellH2IndexFieldTextFiled field = new ShellH2IndexFieldTextFiled(
                this.columnList, this.getColumns());
        this.columnControl = field;
        field.setFlexWidth("100% - 12");
        field.addTextChangeListener((observable, oldValue, newValue) -> {
            this.setColumns(field.getColumns());
            this.setChanged(true);
        });
        TableViewUtil.rowOnCtrlS(field);
        TableViewUtil.selectRowOnMouseClicked(field);
        return field;
    }

    public ShellH2TableComboBox getReferencedTableControl() {
        ShellH2TableComboBox comboBox = new ShellH2TableComboBox();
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

    public ShellH2IndexFieldTextFiled getReferencedColumnControl() {
        this.referencedColumnList = this.loadReferencedColumns();
        ShellH2IndexFieldTextFiled field = new ShellH2IndexFieldTextFiled(
                this.referencedColumnList, this.getReferencedColumns());
        this.referencedColumnControl = field;
        field.setFlexWidth("100% - 12");
        field.addTextChangeListener((observable, oldValue, newValue) -> {
            this.setReferencedColumns(field.getColumns());
            this.setChanged(true);
        });
        TableViewUtil.rowOnCtrlS(field);
        TableViewUtil.selectRowOnMouseClicked(field);
        return field;
    }

    private List<? extends H2Column> loadReferencedColumns() {
        if (this.dbClient == null || StringUtil.isBlank(this.getReferencedTable())) {
            return new ArrayList<>();
        }
        return this.dbClient.selectColumns(this.getReferencedTable());
    }

    private void refreshReferencedColumns() {
        this.referencedColumnList = this.loadReferencedColumns();
        if (this.referencedColumnControl != null) {
            this.referencedColumnControl.setColumnList(this.referencedColumnList);
            this.referencedColumnControl.setColumns(this.getReferencedColumns());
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
    public static H2ForeignKeyControl of(H2ForeignKey foreignKey) {
        return ShellDBForeignKeyControlHelper.of(foreignKey, H2ForeignKeyControl::new);
    }

    /**
     * 将外键列表转换为外键编辑控件列表
     *
     * @param foreignKeys 外键列表
     * @return 外键编辑控件列表
     */
    public static List<H2ForeignKeyControl> of(List<H2ForeignKey> foreignKeys) {
        return ShellDBForeignKeyControlHelper.of(foreignKeys, H2ForeignKeyControl::new);
    }
}
