package cn.oyzh.easyshell.sqlserver.foreignKey;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.column.SqlServerSelectColumnParam;
import cn.oyzh.easyshell.fx.sqlserver.ShellSqlServerSchemaComboBox;
import cn.oyzh.easyshell.fx.sqlserver.table.ShellSqlServerFieldTextFiled;
import cn.oyzh.easyshell.fx.sqlserver.table.ShellSqlServerForeignKeyPolicyComboBox;
import cn.oyzh.easyshell.fx.sqlserver.table.ShellSqlServerTableComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * SqlServer外键组件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerForeignKeyControl extends SqlServerForeignKey {

    /**
     * 数据库客户端
     */
    private ShellSqlServerClient dbClient;

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellSqlServerClient dbClient) {
        this.dbClient = dbClient;
    }

    /**
     * 字段列表
     */
    private List<SqlServerColumn> columnList;

    /**
     * 设置字段列表
     *
     * @param columnList 字段列表
     */
    public void setColumnList(List<SqlServerColumn> columnList) {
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
    public ShellSqlServerFieldTextFiled getColumnControl() {
        try {
            //List<SqlServerColumn> columnList = CacheHelper.get("sqlserver:columnList");
            if (this.columnList == null) {
                this.columnList = new ArrayList<>();
            }
            ShellSqlServerFieldTextFiled textField = new ShellSqlServerFieldTextFiled(columnList, this.getColumns());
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
    public ShellSqlServerSchemaComboBox getReferencedDatabaseControl() {
        try {
            ShellSqlServerSchemaComboBox comboBox = new ShellSqlServerSchemaComboBox();
            //comboBox.init(CacheHelper.get("sqlserver:dbClient"));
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
    public ShellSqlServerTableComboBox getReferencedTableControl() {
        try {
            ShellSqlServerTableComboBox comboBox = new ShellSqlServerTableComboBox();
            //ShellSqlServerClient dbClient = CacheHelper.get("sqlserver:dbClient");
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
    public ShellSqlServerForeignKeyPolicyComboBox getDeletePolicyControl() {
        return ShellDBForeignKeyControlHelper.deletePolicyControl(new ShellSqlServerForeignKeyPolicyComboBox(), this);
    }

    /**
     * 获取引用字段组件
     *
     * @return 引用字段组件
     */
    public ShellSqlServerFieldTextFiled getReferencedColumnControl() {
        try {
            ShellSqlServerFieldTextFiled textField = new ShellSqlServerFieldTextFiled();
            textField.addTextChangeListener((observable, oldValue, newValue) -> this.setReferencedColumns(textField.getSelectedColumns()));
            textField.setFlexWidth("100% - 12");
            Runnable func = () -> {
                textField.clear();
                String dbName = this.getReferencedDatabase();
                String tableName = this.getReferencedTable();
                //ShellSqlServerClient client = CacheHelper.get("sqlserver:dbClient");
                textField.setColumns(this.dbClient.selectColumns(new SqlServerSelectColumnParam(dbName, tableName)));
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
    public ShellSqlServerForeignKeyPolicyComboBox getUpdatePolicyControl() {
        return ShellDBForeignKeyControlHelper.updatePolicyControl(new ShellSqlServerForeignKeyPolicyComboBox(), this);
    }

    /**
     * 将外键转换为外键编辑控件
     *
     * @param foreignKey 外键
     * @return 外键编辑控件
     */
    public static SqlServerForeignKeyControl of(SqlServerForeignKey foreignKey) {
        return ShellDBForeignKeyControlHelper.of(foreignKey, SqlServerForeignKeyControl::new);
    }

    /**
     * 将外键列表转换为外键编辑控件列表
     *
     * @param foreignKeys 外键列表
     * @return 外键编辑控件列表
     */
    public static List<SqlServerForeignKeyControl> of(List<SqlServerForeignKey> foreignKeys) {
        return ShellDBForeignKeyControlHelper.of(foreignKeys, SqlServerForeignKeyControl::new);
    }

    @Override
    public String getReferencedDatabase() {
        return super.getReferencedDatabase() == null ? this.getSchema() : super.getReferencedDatabase();
    }
}
