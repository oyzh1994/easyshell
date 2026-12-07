// 该类已停用：控件入口已上提到模型基类，方言差异由模型类覆写钩子实现，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现或引用。
//import cn.oyzh.fx.db.param.DBColumnSelectParam;
//package cn.oyzh.easyshell.postgresql.foreignKey;
//
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
//import cn.oyzh.fx.db.param.DBColumnSelectParam;
//import cn.oyzh.easyshell.fx.db.ShellDBSchemaComboBox;
//import cn.oyzh.easyshell.fx.db.table.ShellDBFieldTextFiled;
//import cn.oyzh.easyshell.fx.db.table.ShellDBForeignKeyPolicyComboBox;
//import cn.oyzh.easyshell.fx.db.table.ShellDBTableComboBox;
//import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
//import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
//import cn.oyzh.fx.plus.controls.text.field.FXTextField;
//import cn.oyzh.fx.plus.tableview.TableViewUtil;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * PostgreSQL外键组件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class PostgresqlForeignKeyControl extends PostgresqlForeignKey {
//
//    /**
//     * 数据库客户端
//     */
//    private ShellPostgresqlClient dbClient;
//
//    /**
//     * 设置数据库客户端
//     *
//     * @param dbClient 数据库客户端
//     */
//    public void setDbClient(ShellPostgresqlClient dbClient) {
//        this.dbClient = dbClient;
//    }
//
//    /**
//     * 字段列表
//     */
//    private List<PostgresqlColumn> columnList;
//
//    /**
//     * 设置字段列表
//     *
//     * @param columnList 字段列表
//     */
//    public void setColumnList(List<PostgresqlColumn> columnList) {
//        this.columnList = columnList;
//    }
//
//    /**
//     * 创建名称编辑控件
//     *
//     * @return 名称编辑控件
//     */
//    public FXTextField getNameControl() {
//        return ShellDBForeignKeyControlHelper.nameControl(this);
//    }
//
//    /**
//     * 获取外键字段组件
//     *
//     * @return 外键字段组件
//     */
//    public ShellDBFieldTextFiled getColumnControl() {
//        try {
//            //List<PostgresqlColumn> columnList = CacheHelper.get("postgresql:columnList");
//            if (this.columnList == null) {
//                this.columnList = new ArrayList<>();
//            }
//            ShellDBFieldTextFiled textField = new ShellDBFieldTextFiled(columnList, this.getColumns());
//            textField.addTextChangeListener((observable, oldValue, newValue) -> this.setColumns(textField.getSelectedColumns()));
//            textField.setFlexWidth("100% - 12");
//            TableViewUtil.rowOnCtrlS(textField);
//            TableViewUtil.selectRowOnMouseClicked(textField);
//            return textField;
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//        return null;
//    }
//
//    /**
//     * 获取引用模式组件
//     *
//     * @return 引用模式组件
//     */
//    public ShellDBSchemaComboBox getReferencedDatabaseControl() {
//        try {
//            ShellDBSchemaComboBox comboBox = new ShellDBSchemaComboBox();
//            //comboBox.init(CacheHelper.get("postgresql:dbClient"));
//            comboBox.init(this.dbClient);
//            comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setReferencedDatabase(newValue));
//            comboBox.selectFirstIfNull(this.getReferencedDatabase());
//            TableViewUtil.rowOnCtrlS(comboBox);
//            TableViewUtil.selectRowOnMouseClicked(comboBox);
//            return comboBox;
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//        return null;
//    }
//
//    /**
//     * 获取引用表组件
//     *
//     * @return 引用表组件
//     */
//    public ShellDBTableComboBox getReferencedTableControl() {
//        try {
//            ShellDBTableComboBox comboBox = new ShellDBTableComboBox();
//            //ShellPostgresqlClient dbClient = CacheHelper.get("postgresql:dbClient");
//            comboBox.init(this.getReferencedDatabase(), this.dbClient);
//            comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setReferencedTable(newValue));
//            comboBox.selectFirstIfNull(this.getReferencedTable());
//            this.referencedDatabaseProperty().addListener((observable, oldValue, newValue) -> {
//                comboBox.init(this.getReferencedDatabase(), dbClient);
//                comboBox.selectFirst();
//            });
//            TableViewUtil.rowOnCtrlS(comboBox);
//            TableViewUtil.selectRowOnMouseClicked(comboBox);
//            return comboBox;
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//        return null;
//    }
//
//    /**
//     * 创建删除策略选择控件
//     *
//     * @return 删除策略选择控件
//     */
//    public ShellDBForeignKeyPolicyComboBox getDeletePolicyControl() {
//        return ShellDBForeignKeyControlHelper.deletePolicyControl(new ShellDBForeignKeyPolicyComboBox(DBDialect.POSTGRESQL), this);
//    }
//
//    /**
//     * 获取引用字段组件
//     *
//     * @return 引用字段组件
//     */
//    public ShellDBFieldTextFiled getReferencedColumnControl() {
//        try {
//            ShellDBFieldTextFiled textField = new ShellDBFieldTextFiled();
//            textField.addTextChangeListener((observable, oldValue, newValue) -> this.setReferencedColumns(textField.getSelectedColumns()));
//            textField.setFlexWidth("100% - 12");
//            Runnable func = () -> {
//                textField.clear();
//                String dbName = this.getReferencedDatabase();
//                String tableName = this.getReferencedTable();
//                //ShellPostgresqlClient client = CacheHelper.get("postgresql:dbClient");
//                textField.setColumns(this.dbClient.selectColumns(new DBColumnSelectParam(dbName, dbName, tableName)));
//                textField.setSelectedColumns(this.getReferencedColumns());
//            };
//            this.referencedTableProperty().addListener((observable, oldValue, newValue) -> func.run());
//            func.run();
//            TableViewUtil.rowOnCtrlS(textField);
//            TableViewUtil.selectRowOnMouseClicked(textField);
//            return textField;
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//        return null;
//    }
//
//    /**
//     * 创建更新策略选择控件
//     *
//     * @return 更新策略选择控件
//     */
//    public ShellDBForeignKeyPolicyComboBox getUpdatePolicyControl() {
//        return ShellDBForeignKeyControlHelper.updatePolicyControl(new ShellDBForeignKeyPolicyComboBox(DBDialect.POSTGRESQL), this);
//    }
//
//    /**
//     * 将外键转换为外键编辑控件
//     *
//     * @param foreignKey 外键
//     * @return 外键编辑控件
//     */
//    public static PostgresqlForeignKeyControl of(PostgresqlForeignKey foreignKey) {
//        return ShellDBForeignKeyControlHelper.of(foreignKey, PostgresqlForeignKeyControl::new);
//    }
//
//    /**
//     * 将外键列表转换为外键编辑控件列表
//     *
//     * @param foreignKeys 外键列表
//     * @return 外键编辑控件列表
//     */
//    public static List<PostgresqlForeignKeyControl> of(List<PostgresqlForeignKey> foreignKeys) {
//        return ShellDBForeignKeyControlHelper.of(foreignKeys, PostgresqlForeignKeyControl::new);
//    }
//
//    @Override
//    public String getReferencedDatabase() {
//        return super.getReferencedDatabase() == null ? this.getSchema() : super.getReferencedDatabase();
//    }
//}
//