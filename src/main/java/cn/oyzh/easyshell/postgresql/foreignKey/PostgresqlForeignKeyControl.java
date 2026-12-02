package cn.oyzh.easyshell.postgresql.foreignKey;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.column.PostgresqlSelectColumnParam;
import cn.oyzh.easyshell.fx.postgresql.ShellPostgresqlSchemaComboBox;
import cn.oyzh.easyshell.fx.postgresql.table.ShellPostgresqlFieldTextFiled;
import cn.oyzh.easyshell.fx.postgresql.table.ShellPostgresqlForeignKeyPolicyComboBox;
import cn.oyzh.easyshell.fx.postgresql.table.ShellPostgresqlTableComboBox;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * PostgreSQL外键组件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlForeignKeyControl extends PostgresqlForeignKey {

    /**
     * 数据库客户端
     */
    private ShellPostgresqlClient dbClient;

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellPostgresqlClient dbClient) {
        this.dbClient = dbClient;
    }

    /**
     * 字段列表
     */
    private List<PostgresqlColumn> columnList;

    /**
     * 设置字段列表
     *
     * @param columnList 字段列表
     */
    public void setColumnList(List<PostgresqlColumn> columnList) {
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
    public ShellPostgresqlFieldTextFiled getColumnControl() {
        try {
            //List<PostgresqlColumn> columnList = CacheHelper.get("postgresql:columnList");
            if (this.columnList == null) {
                this.columnList = new ArrayList<>();
            }
            ShellPostgresqlFieldTextFiled textField = new ShellPostgresqlFieldTextFiled(columnList, this.getColumns());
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
    public ShellPostgresqlSchemaComboBox getReferencedDatabaseControl() {
        try {
            ShellPostgresqlSchemaComboBox comboBox = new ShellPostgresqlSchemaComboBox();
            //comboBox.init(CacheHelper.get("postgresql:dbClient"));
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
    public ShellPostgresqlTableComboBox getReferencedTableControl() {
        try {
            ShellPostgresqlTableComboBox comboBox = new ShellPostgresqlTableComboBox();
            //ShellPostgresqlClient dbClient = CacheHelper.get("postgresql:dbClient");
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
    public ShellPostgresqlForeignKeyPolicyComboBox getDeletePolicyControl() {
        return ShellDBForeignKeyControlHelper.deletePolicyControl(new ShellPostgresqlForeignKeyPolicyComboBox(), this);
    }

    /**
     * 获取引用字段组件
     *
     * @return 引用字段组件
     */
    public ShellPostgresqlFieldTextFiled getReferencedColumnControl() {
        try {
            ShellPostgresqlFieldTextFiled textField = new ShellPostgresqlFieldTextFiled();
            textField.addTextChangeListener((observable, oldValue, newValue) -> this.setReferencedColumns(textField.getSelectedColumns()));
            textField.setFlexWidth("100% - 12");
            Runnable func = () -> {
                textField.clear();
                String dbName = this.getReferencedDatabase();
                String tableName = this.getReferencedTable();
                //ShellPostgresqlClient client = CacheHelper.get("postgresql:dbClient");
                textField.setColumns(this.dbClient.selectColumns(new PostgresqlSelectColumnParam(dbName, tableName)));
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
    public ShellPostgresqlForeignKeyPolicyComboBox getUpdatePolicyControl() {
        return ShellDBForeignKeyControlHelper.updatePolicyControl(new ShellPostgresqlForeignKeyPolicyComboBox(), this);
    }

    /**
     * 将外键转换为外键编辑控件
     *
     * @param foreignKey 外键
     * @return 外键编辑控件
     */
    public static PostgresqlForeignKeyControl of(PostgresqlForeignKey foreignKey) {
        return ShellDBForeignKeyControlHelper.of(foreignKey, PostgresqlForeignKeyControl::new);
    }

    /**
     * 将外键列表转换为外键编辑控件列表
     *
     * @param foreignKeys 外键列表
     * @return 外键编辑控件列表
     */
    public static List<PostgresqlForeignKeyControl> of(List<PostgresqlForeignKey> foreignKeys) {
        return ShellDBForeignKeyControlHelper.of(foreignKeys, PostgresqlForeignKeyControl::new);
    }

    @Override
    public String getReferencedDatabase() {
        return super.getReferencedDatabase() == null ? this.getSchema() : super.getReferencedDatabase();
    }
}
