package cn.oyzh.easyshell.oracle.foreignKey;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.oracle.column.OracleSelectColumnParam;
import cn.oyzh.easyshell.fx.oracle.ShellOracleSchemaComboBox;
import cn.oyzh.easyshell.fx.oracle.table.ShellOracleFieldTextFiled;
import cn.oyzh.easyshell.fx.oracle.table.ShellOracleForeignKeyPolicyComboBox;
import cn.oyzh.easyshell.fx.oracle.table.ShellOracleTableComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * Oracle外键组件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleForeignKeyControl extends OracleForeignKey {

    /**
     * 数据库客户端
     */
    private ShellOracleClient dbClient;

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellOracleClient dbClient) {
        this.dbClient = dbClient;
    }

    /**
     * 字段列表
     */
    private List<OracleColumn> columnList;

    /**
     * 设置字段列表
     *
     * @param columnList 字段列表
     */
    public void setColumnList(List<OracleColumn> columnList) {
        this.columnList = columnList;
    }

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public FXTextField getNameControl() {
        return ShellDBForeignKeyControlHelper.nameControl(this);
    }

    /**
     * 获取外键字段组件
     *
     * @return 外键字段组件
     */
    public ShellOracleFieldTextFiled getColumnControl() {
        try {
            if (this.columnList == null) {
                this.columnList = new ArrayList<>();
            }
            ShellOracleFieldTextFiled textField = new ShellOracleFieldTextFiled(columnList, this.getColumns());
            textField.addTextChangeListener((observable, oldValue, newValue) -> this.setColumns(textField.getSelectedColumns()));
            textField.setFlexWidth("100% - 12");
            TableViewUtil.rowOnCtrlS(textField);
            TableViewUtil.selectRowOnMouseClicked(textField);
            return textField;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /**
     * 获取引用模式组件
     *
     * @return 引用模式组件
     */
    public ShellOracleSchemaComboBox getReferencedDatabaseControl() {
        try {
            ShellOracleSchemaComboBox comboBox = new ShellOracleSchemaComboBox();
            comboBox.init(this.dbClient);
            comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setReferencedDatabase(newValue));
            comboBox.selectFirstIfNull(this.getReferencedDatabase());
            TableViewUtil.rowOnCtrlS(comboBox);
            TableViewUtil.selectRowOnMouseClicked(comboBox);
            return comboBox;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /**
     * 获取引用表组件
     *
     * @return 引用表组件
     */
    public ShellOracleTableComboBox getReferencedTableControl() {
        try {
            ShellOracleTableComboBox comboBox = new ShellOracleTableComboBox();
            comboBox.init(this.getReferencedDatabase(), this.dbClient);
            comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setReferencedTable(newValue));
            comboBox.selectFirstIfNull(this.getReferencedTable());
            this.referencedDatabaseProperty().addListener((observable, oldValue, newValue) -> {
                comboBox.init(this.getReferencedDatabase(), dbClient);
                comboBox.selectFirst();
            });
            TableViewUtil.rowOnCtrlS(comboBox);
            TableViewUtil.selectRowOnMouseClicked(comboBox);
            return comboBox;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /**
     * 创建删除策略选择控件
     *
     * @return 删除策略选择控件
     */
    public ShellOracleForeignKeyPolicyComboBox getDeletePolicyControl() {
        return ShellDBForeignKeyControlHelper.deletePolicyControl(new ShellOracleForeignKeyPolicyComboBox(), this);
    }

    /**
     * 获取引用字段组件
     *
     * @return 引用字段组件
     */
    public ShellOracleFieldTextFiled getReferencedColumnControl() {
        try {
            ShellOracleFieldTextFiled textField = new ShellOracleFieldTextFiled();
            textField.addTextChangeListener((observable, oldValue, newValue) -> this.setReferencedColumns(textField.getSelectedColumns()));
            textField.setFlexWidth("100% - 12");
            Runnable func = () -> {
                textField.clear();
                String dbName = this.getReferencedDatabase();
                String tableName = this.getReferencedTable();
                //ShellOracleClient client = CacheHelper.get("oracle:dbClient");
                textField.setColumns(this.dbClient.selectColumns(new OracleSelectColumnParam(dbName, tableName)));
                textField.setSelectedColumns(this.getReferencedColumns());
            };
            this.referencedTableProperty().addListener((observable, oldValue, newValue) -> func.run());
            func.run();
            TableViewUtil.rowOnCtrlS(textField);
            TableViewUtil.selectRowOnMouseClicked(textField);
            return textField;
        } catch (Exception ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /**
     * 创建更新策略选择控件
     *
     * @return 更新策略选择控件
     */
    public ShellOracleForeignKeyPolicyComboBox getUpdatePolicyControl() {
        return ShellDBForeignKeyControlHelper.updatePolicyControl(new ShellOracleForeignKeyPolicyComboBox(), this);
    }

    /**
     * 将外键转换为外键编辑控件
     *
     * @param foreignKey 外键
     * @return 外键编辑控件
     */
    public static OracleForeignKeyControl of(OracleForeignKey foreignKey) {
        return ShellDBForeignKeyControlHelper.of(foreignKey, OracleForeignKeyControl::new);
    }

    /**
     * 将外键列表转换为外键编辑控件列表
     *
     * @param foreignKeys 外键列表
     * @return 外键编辑控件列表
     */
    public static List<OracleForeignKeyControl> of(List<OracleForeignKey> foreignKeys) {
        return ShellDBForeignKeyControlHelper.of(foreignKeys, OracleForeignKeyControl::new);
    }

    @Override
    public String getReferencedDatabase() {
        return super.getReferencedDatabase() == null ? this.getSchema() : super.getReferencedDatabase();
    }
}
