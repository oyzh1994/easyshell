package cn.oyzh.easyshell.db;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.easyshell.fx.db.ShellDBSelectTextField;
import cn.oyzh.easyshell.fx.db.table.ShellDBFieldTextFiled;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 外键编辑控件公共构造器。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBForeignKeyControlHelper {

    // 旧的外键策略集合已按方言拆分，由 fx-db 的 DBForeignKeyDeletePolicyComboBox /
    // DBForeignKeyUpdatePolicyComboBox 各自维护（ON DELETE 与 ON UPDATE 支持集不同）。
    //private static final List<String> POLICIES = List.of(
    //        "NO ACTION", "RESTRICT", "CASCADE", "SET NULL", "SET DEFAULT");

    /**
     * 构造ShellDBForeignKeyControlHelper实例
     */
    private ShellDBForeignKeyControlHelper() {
    }

    /**
     * 构造名称编辑控件（名称为空时自动生成）。
     *
     * @param foreignKey 外键
     * @return 名称编辑控件
     */
    public static ClearableTextField nameControl(DBForeignKey foreignKey) {
        try {
            ClearableTextField textField = new ClearableTextField();
            textField.setPromptText(I18nHelper.pleaseInputName());
            if (StringUtil.isEmpty(foreignKey.getName())) {
                foreignKey.setName(DBUtil.genForeignKeyName());
            }
            textField.addTextChangeListener((observable, oldValue, newValue) -> foreignKey.setName(newValue));
            textField.setText(foreignKey.getName());
            TableViewUtil.rowOnCtrlS(textField);
            TableViewUtil.selectRowOnMouseClicked(textField);
            return textField;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 构造名称编辑控件（不自动生成名称，可标记变更）。
     *
     * @param foreignKey  外键
     * @param markChanged 编辑后是否标记为已变更
     * @return 名称编辑控件
     */
    public static ClearableTextField nameControl(DBForeignKey foreignKey, boolean markChanged) {
        ClearableTextField textField = new ClearableTextField();
        textField.setText(foreignKey.getName());
        textField.setPromptText(I18nHelper.pleaseInputName());
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            foreignKey.setName(newValue);
            if (markChanged) {
                foreignKey.setChanged(true);
            }
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造字段选择控件。
     *
     * @param foreignKey 外键
     * @param columnList 候选字段列表
     * @return 字段选择控件
     */
    public static ShellDBFieldTextFiled columnControl(DBForeignKey foreignKey, List<? extends DBColumn> columnList) {
        List<? extends DBColumn> columns = columnList == null ? new ArrayList<>() : columnList;
        ShellDBFieldTextFiled textField = new ShellDBFieldTextFiled(columns, foreignKey.getColumns());
        textField.setFlexWidth("100% - 12");
        textField.addTextChangeListener((observable, oldValue, newValue) ->
                foreignKey.setColumns(textField.getSelectedColumns()));
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造引用库/模式选择控件（库级方言列数据库，模式级方言列模式）。
     *
     * @param foreignKey 外键
     * @param client     数据库客户端
     * @return 引用模式选择控件
     */
    public static ShellDBSelectTextField referencedDatabaseControl(DBForeignKey foreignKey, DBClient client) {
        ShellDBSelectTextField field = new ShellDBSelectTextField();
        List<String> scopes = new ArrayList<>();
        if (client.getDialect().supportDatabase() && !client.getDialect().supportSchema()) {
            List<? extends DBDatabase> databases = client.selectDatabases();
            if (databases != null) {
                scopes.addAll(databases.stream().map(DBDatabase::getName).toList());
            }
        } else {
            String dbName = foreignKey.getDbName();
            List<? extends DBSchema> schemas;
            if (StringUtil.isNotBlank(dbName) && client.getDialect().connectByDatabase()) {
                schemas = client.selectSchemas(dbName);
            } else {
                schemas = client.selectSchemas();
            }
            if (schemas != null) {
                scopes.addAll(schemas.stream().map(DBSchema::getName).toList());
            }
        }
        field.setItems(scopes);
        field.selectedItemChanged(foreignKey::setReferencedDatabase);
        String selected = foreignKey.getReferencedDatabase();
        if (StringUtil.isBlank(selected) && !scopes.isEmpty()) {
            selected = scopes.get(0);
        }
        field.selectItemQuiet(selected);
        TableViewUtil.rowOnCtrlS(field);
        TableViewUtil.selectRowOnMouseClicked(field);
        return field;
    }

    /**
     * 构造引用表选择控件。
     *
     * @param foreignKey 外键
     * @param client     数据库客户端
     * @return 引用表选择控件
     */
    public static ShellDBSelectTextField referencedTableControl(DBForeignKey foreignKey, DBClient client) {
        ShellDBSelectTextField field = new ShellDBSelectTextField();
        initReferencedTable(field, foreignKey, client);
        field.selectedItemChanged(foreignKey::setReferencedTable);
        String selected = foreignKey.getReferencedTable();
        if (StringUtil.isBlank(selected) && !field.getAllItems().isEmpty()) {
            selected = field.getAllItems().get(0);
        }
        field.selectItemQuiet(selected);
        foreignKey.referencedDatabaseProperty().addListener((observable, oldValue, newValue) -> {
            initReferencedTable(field, foreignKey, client);
            field.selectItemQuiet(null);
        });
        TableViewUtil.rowOnCtrlS(field);
        TableViewUtil.selectRowOnMouseClicked(field);
        return field;
    }

    /**
     * 按方言作用域初始化引用表候选。
     * <p>
     * 库+模式方言（PostgreSQL、SQL Server、DB2）的“引用库/模式”选的是模式，
     * 不能当数据库名传给表查询，否则会去连接一个同名数据库。
     *
     * @param field      引用表输入框
     * @param foreignKey 外键
     * @param client     数据库客户端
     */
    private static void initReferencedTable(ShellDBSelectTextField field, DBForeignKey foreignKey, DBClient client) {
        String scope = foreignKey.getReferencedDatabase();
        List<? extends DBTable> tables;
        if (client.getDialect().supportDatabase() && client.getDialect().supportSchema()) {
            String dbName = client.getDialect().connectByDatabase() ? foreignKey.getDbName() : null;
            tables = client.selectTablesSimple(dbName, scope);
        } else {
            tables = client.selectTablesSimple(null, scope);
        }
        List<String> names = tables == null ? new ArrayList<>() : tables.stream().map(DBTable::getName).toList();
        field.setItems(names);
    }

    /**
     * 构造引用字段选择控件。
     *
     * @param foreignKey 外键
     * @param client     数据库客户端
     * @param schema     引用表的模式名称
     * @return 引用字段选择控件
     */
    public static ShellDBFieldTextFiled referencedColumnControl(DBForeignKey foreignKey, DBClient client, String schema) {
        ShellDBFieldTextFiled textField = new ShellDBFieldTextFiled();
        textField.setFlexWidth("100% - 12");
        textField.addTextChangeListener((observable, oldValue, newValue) ->
                foreignKey.setReferencedColumns(textField.getSelectedColumns()));
        Runnable func = () -> {
            textField.clear();
            String tableName = foreignKey.getReferencedTable();
            // 新增外键或尚未选引用表时，字段列表只能为空。
            // 不能拿 null 当库名/表名查库，否则 MySQL 会拼出 Unknown database 'null'，
            // 并且异常会从 PropertyValueFactory 的反射调用里抛出。
            List<? extends DBColumn> columns = List.of();
            if (client != null && StringUtil.isNotBlank(tableName)) {
                boolean supportDatabase = client.getDialect().supportDatabase();
                boolean supportSchema = client.getDialect().supportSchema();
                String scope = foreignKey.getReferencedDatabase();
                String dbName;
                String scopeSchema;
                if (supportSchema) {
                    // 库+模式方言的“引用库/模式”下拉实际选的是模式，不能当库名建连接，
                    // 模式要放到 schema 参数里；但“连接用库名”仍必须按方言的连接作用域处理。
                    // 旧实现：dbName = null。SQL Server 是 connectByDatabase() 方言，连接按库划分，
                    // 库名为空会连到 master，查不到当前库模式下的表字段——“被引用字段”下拉恒为空。
                    // 【已取代】connectByDatabase 方言传外键所属库建连接，模式仍放 schema 参数；
                    // H2/达梦/Oracle/DB2 等非 connectByDatabase 模式方言保持传 null，沿用连接配置的库。
                    dbName = client.getDialect().connectByDatabase() ? foreignKey.getDbName() : null;
                    scopeSchema = StringUtil.blankToDefault(scope, schema);
                } else {
                    // 纯库级方言（MySQL/MariaDB/SQLite）仍然按引用库连接。
                    dbName = StringUtil.blankToDefault(scope, foreignKey.getDbName());
                    scopeSchema = null;
                }
                // 单连接方言（SQLite）客户端会把空库名兜底成默认库（main），允许空作用域查询；
                // 按库连接方言（MySQL/MariaDB）空库名会拼出 Unknown database 'null'，必须拦截。
                if (!supportDatabase || client.getDialect().connectSingle()
                        || StringUtil.isNotBlank(dbName) || StringUtil.isNotBlank(scopeSchema)) {
                    columns = client.selectColumns(new DBColumnSelectParam(dbName, scopeSchema, tableName));
                }
            }
            textField.setColumns(columns);
            textField.setSelectedColumns(foreignKey.getReferencedColumns());
        };
        foreignKey.referencedTableProperty().addListener((observable, oldValue, newValue) -> func.run());
        func.run();
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造删除策略选择控件。
     *
     * @param comboBox   方言提供的策略下拉框
     * @param foreignKey 外键
     * @param <C>        下拉框类型
     * @return 删除策略选择控件
     */
    public static <C extends FXComboBox<String>> C deletePolicyControl(C comboBox, DBForeignKey foreignKey) {
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> foreignKey.setDeletePolicy(newValue));
        comboBox.selectFirstIfNull(foreignKey.getDeletePolicy());
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 构造更新策略选择控件。
     *
     * @param comboBox   方言提供的策略下拉框
     * @param foreignKey 外键
     * @param <C>        下拉框类型
     * @return 更新策略选择控件
     */
    public static <C extends FXComboBox<String>> C updatePolicyControl(C comboBox, DBForeignKey foreignKey) {
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> foreignKey.setUpdatePolicy(newValue));
        comboBox.selectFirstIfNull(foreignKey.getUpdatePolicy());
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    // 原生 ComboBox 的笼统策略控件已废弃：H2、SQLite 现与其他方言一样走上面的泛型
    // deletePolicyControl/updatePolicyControl，由方言专属的新组件提供选项。
    //public static ComboBox<String> deletePolicyControl(DBForeignKey foreignKey) {
    //    return policyControl(foreignKey.getDeletePolicy(), foreignKey::setDeletePolicy, foreignKey);
    //}
    //
    //public static ComboBox<String> updatePolicyControl(DBForeignKey foreignKey) {
    //    return policyControl(foreignKey.getUpdatePolicy(), foreignKey::setUpdatePolicy, foreignKey);
    //}
    //
    //private static ComboBox<String> policyControl(String value, Consumer<String> setter, DBForeignKey foreignKey) {
    //    ComboBox<String> comboBox = new ComboBox<>();
    //    comboBox.getItems().setAll(POLICIES);
    //    comboBox.setValue(StringUtil.blankToDefault(value, "NO ACTION"));
    //    comboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
    //        setter.accept(newValue);
    //        foreignKey.setChanged(true);
    //    });
    //    TableViewUtil.selectRowOnMouseClicked(comboBox);
    //    return comboBox;
    //}

    /**
     * 将外键转换为外键编辑控件。
     *
     * @param foreignKey 外键
     * @param creator    控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 外键编辑控件
     */
    public static <M extends DBForeignKey, C extends DBForeignKey & ObjectCopier<M>> C of(M foreignKey, Supplier<C> creator) {
        C control = creator.get();
        control.copy(foreignKey);
        return control;
    }

    /**
     * 将外键列表转换为外键编辑控件列表。
     *
     * @param foreignKeys 外键列表
     * @param creator     控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 外键编辑控件列表
     */
    public static <M extends DBForeignKey, C extends DBForeignKey & ObjectCopier<M>> List<C> of(List<M> foreignKeys, Supplier<C> creator) {
        List<C> controls = new ArrayList<>();
        if (foreignKeys != null) {
            for (M foreignKey : foreignKeys) {
                controls.add(of(foreignKey, creator));
            }
        }
        return controls;
    }
}
