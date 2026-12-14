package cn.oyzh.easyshell.db;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.param.DBColumnSelectParam;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.ui.DBDatabaseComboBox;
import cn.oyzh.fx.db.table.DBTableComboBox;
import cn.oyzh.easyshell.fx.db.table.ShellDBFieldTextFiled;
import cn.oyzh.fx.db.ui.DBSchemaComboBox;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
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
            ex.printStackTrace();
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
    public static FXComboBox<String> referencedDatabaseControl(DBForeignKey foreignKey, DBClient client) {
        // 库级方言（MySQL、MariaDB）的模式列表为空，引用库要列数据库；
        // 模式级方言沿用模式下拉，否则这里会是一个永远没有选项的空列表。
        FXComboBox<String> comboBox;
        if (client.getDialect().supportDatabase() && !client.getDialect().supportSchema()) {
            DBDatabaseComboBox databaseComboBox = new DBDatabaseComboBox();
            databaseComboBox.init(client);
            comboBox = databaseComboBox;
        } else {
            DBSchemaComboBox schemaComboBox = new DBSchemaComboBox();
            // 旧实现：schemaComboBox.init(client) 内部走无参 selectSchemas()，对 SQL Server 会用连接
            // 配置里的库；连接未指定库时落到 master，下拉只剩 db_* 系统角色，当前库的用户模式全不可见。
            // 【已取代】按外键所属库显式查询模式列表，与树节点 selectSchemas(dbName()) 对齐。
            String dbName = foreignKey.getDbName();
            if (StringUtil.isNotBlank(dbName) && client.getDialect().connectByDatabase()) {
                List<? extends DBSchema> schemas = client.selectSchemas(dbName);
                if (schemas != null && !schemas.isEmpty()) {
                    schemaComboBox.setItem(schemas.stream().map(DBSchema::getName).toList());
                }
            } else {
                schemaComboBox.init(client);
            }
            comboBox = schemaComboBox;
        }
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> foreignKey.setReferencedDatabase(newValue));
        comboBox.selectFirstIfNull(foreignKey.getReferencedDatabase());
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 构造引用表选择控件。
     *
     * @param foreignKey 外键
     * @param client     数据库客户端
     * @return 引用表选择控件
     */
    public static DBTableComboBox referencedTableControl(DBForeignKey foreignKey, DBClient client) {
        DBTableComboBox comboBox = new DBTableComboBox();
        initReferencedTable(comboBox, foreignKey, client);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> foreignKey.setReferencedTable(newValue));
        comboBox.selectFirstIfNull(foreignKey.getReferencedTable());
        foreignKey.referencedDatabaseProperty().addListener((observable, oldValue, newValue) -> {
            initReferencedTable(comboBox, foreignKey, client);
            comboBox.selectFirst();
        });
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 按方言作用域初始化引用表下拉。
     * <p>
     * 库+模式方言（PostgreSQL、SQL Server、DB2）的“引用库/模式”下拉选的是模式，
     * 不能当数据库名传给表查询，否则会去连接一个同名数据库。
     *
     * @param comboBox   引用表下拉
     * @param foreignKey 外键
     * @param client     数据库客户端
     */
    private static void initReferencedTable(DBTableComboBox comboBox, DBForeignKey foreignKey, DBClient client) {
        String scope = foreignKey.getReferencedDatabase();
        // 四参重载明确区分库名和模式名；单作用域方言继续用单参重载。
        if (client.getDialect().supportDatabase() && client.getDialect().supportSchema()) {
            // 旧实现：comboBox.init(null, scope, null, client) 把库名写死为 null。SQL Server 连接按库划分，
            // 库名为空时连到 master，再按引用模式查表必然为空（即使模式名正确）。
            // 【已取代】显式传入外键所属库，与「库+模式」作用域一致；H2 等单连接方言库名本来就为空，不受影响。
            String dbName = client.getDialect().connectByDatabase() ? foreignKey.getDbName() : null;
            comboBox.init(dbName, scope, null, client);
        } else {
            comboBox.init(scope, client);
        }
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
