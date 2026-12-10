package cn.oyzh.easyshell.trees.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBFunctionsTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBProceduresTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBQueriesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBIndexesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTriggersTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBTypesTreeItem;
import cn.oyzh.easyshell.dameng.object.DamengRoutineParam;
import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
import cn.oyzh.easyshell.mariadb.object.MariadbRoutineParam;
import cn.oyzh.easyshell.mysql.object.MysqlRoutineParam;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRoutineParam;
import cn.oyzh.easyshell.sqlserver.object.SqlServerRoutineParam;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

// 旧实现（按具体基类逐层判定）依赖以下 import，随实现一并注释保留待清理：
// import cn.oyzh.easyshell.trees.db.scope.ShellDBDatabaseTreeItem;
// ShellDBSchemaTreeItem 已重新启用（closeScopeChildren 需要按模式节点关闭子作用域）

/**
 * 数据库树节点基类
 * <p>
 * 统一客户端、连接信息、方言与作用域的获取方式，替代各数据库重复的
 * {@code ShellXxxTreeItem} 强转代码。
 *
 * @param <V> 节点值类型
 * @param <C> 客户端类型
 * @author oyzh
 * @since 2026-12-02
 */
public abstract class ShellDBTreeItem<V extends RichTreeItemValue, C extends ShellBaseClient & DBClient> extends RichTreeItem<V> implements DBDialectObject, ShellFunctionTarget<C>, ShellProcedureTarget<C> {

    /**
     * 构造数据库树节点
     *
     * @param treeView 树视图
     */
    protected ShellDBTreeItem(RichTreeView treeView) {
        super(treeView);
    }

    @Override
    @SuppressWarnings("unchecked")
    public ShellDBTreeView<C> getTreeView() {
        return (ShellDBTreeView<C>) super.getTreeView();
    }

    /**
     * 获取数据库客户端
     *
     * @return 客户端
     */
    public C client() {
        ShellDBTreeView<C> treeView = this.getTreeView();
        return treeView == null ? null : treeView.getClient();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect connect() {
        C client = this.client();
        return client == null ? null : client.getShellConnect();
    }

    // 旧实现：与 connect() 完全等价（仅别名），已统一为基类 connect()，原文注释保留待清理
//    /**
//     * 获取连接信息
//     *
//     * @return 连接信息
//     */
//    public ShellConnect info() {
//        return this.connect();
//    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        C client = this.client();
        return client == null ? null : client.connectName();
    }

    // 旧实现：与 connectName() 完全等价（仅别名），已统一为基类 connectName()，原文注释保留待清理
//    /**
//     * 获取连接名称
//     *
//     * @return 连接名称
//     */
//    public String infoName() {
//        return this.connectName();
//    }

    @Override
    public DBDialect getDialect() {
        C client = this.client();
        return client == null ? null : client.getDialect();
    }

    @Override
    public boolean itemVisible() {
        return this.isVisible();
    }

    /**
     * 获取所属作用域名称（数据库名称或模式名称）
     * <p>
     * 沿父节点链查找最近的 {@link ShellDBScopeItem}；自身即作用域节点时由子类覆写自报名称，
     * 此处跳过以避免递归调用。
     *
     * @return 作用域名称，未找到时返回null
     */
    public String scopeName() {
        return this.scopeValue(ShellDBScopeItem::scopeName);
    }

    /**
     * 获取所属库名称
     * <p>
     * 没有独立数据库节点的方言（如 H2、SQLite）由根节点自报库名；模式节点自身没有库维度，
     * 会继续向上找到库节点或根节点。
     *
     * @return 库名称，未找到时返回null
     */
    public String dbName() {
        return this.scopeValue(ShellDBScopeItem::dbName);
    }

    /**
     * 获取所属模式名称
     * <p>
     * 没有独立模式节点的方言返回null，调用方按库维度处理。
     *
     * @return 模式名称，未找到时返回null
     */
    public String schema() {
        return this.scopeValue(ShellDBScopeItem::schema);
    }

    /**
     * 关闭下层作用域子节点
     * <p>
     * 分层方言（库下再分模式）关闭或删除库时，先关闭模式子节点，各标签页才能感知关闭；
     * 扁平方言（库即模式）没有模式子节点，调用无副作用。
     */
    public void closeScopeChildren() {
        for (TreeItem<?> item : this.unfilteredChildren()) {
            if (item instanceof ShellDBSchemaTreeItem<?, ?, ?, ?> schemaItem) {
                schemaItem.closeDB();
            }
        }
    }

    /**
     * 删除当前作用域（模板方法）
     * <p>
     * 删除的差异只在「删什么维度」这一处：节点自身带模式维度时删模式，否则删整个库。判定依据是
     * {@link #schema()}——模式节点自报模式名，库节点自身没有模式维度、会继续向父链查找，
     * 最终返回 null。
     * <p>
     * 方言节点因此不需要再各自实现「删库」或「删模式」：它们原先都只是把调用转发给父节点，
     * 而父节点最终也只是调用客户端的同名方法。
     *
     * @return 是否成功
     */
    protected boolean dropScope() {
        String schema = this.schema();
        if (schema == null) {
            return this.client().dropDatabase(this.dbName());
        }
        return this.client().dropSchema(this.dbName(), schema);
    }

    /**
     * 是否支持整库级数据操作（转储、传输）
     * <p>
     * 存在模式层级的方言（库-模式-对象）整库操作无法定位到对象，导出与传输都必须先选模式；
     * 只有库层级的方言（如 MySQL、MariaDB）才支持整库操作。判据直接取方言声明，
     * 避免各方言节点按类型各自判断。
     *
     * @return 结果
     */
    protected boolean supportWholeDatabase() {
        DBDialect dialect = this.getDialect();
        return dialect != null && !dialect.supportSchema();
    }

    /**
     * 构建整库转储菜单项
     * <p>
     * 存在模式层级的方言不支持整库转储，菜单项以禁用态保留，提示用户改在模式节点操作。
     *
     * @param action 转储动作
     * @return 菜单项
     */
    protected FXMenuItem wholeDatabaseDumpMenuItem(Runnable action) {
        return this.disableIfWholeDatabaseUnsupported(MenuItemHelper.dumpData(action));
    }

    /**
     * 构建整库传输菜单项
     * <p>
     * 与转储同理：模式层级的方言必须先选模式，整库传输项以禁用态保留。
     *
     * @param action 传输动作
     * @return 菜单项
     */
    protected FXMenuItem wholeDatabaseTransportMenuItem(Runnable action) {
        return this.disableIfWholeDatabaseUnsupported(MenuItemHelper.transportData(action));
    }

    /**
     * 整库操作不支持时置灰
     *
     * @param item 菜单项
     * @param <M>  菜单项类型
     * @return 菜单项
     */
    private <M extends MenuItem> M disableIfWholeDatabaseUnsupported(M item) {
        item.setDisable(!this.supportWholeDatabase());
        return item;
    }

    /**
     * 整库操作不支持的提示
     * <p>
     * 禁用态菜单项不会触发动作，此方法作为兜底：方言节点若手工调用整库操作，
     * 也会给出统一提示而不是静默失败。
     */
    protected void wholeDatabaseUnsupported() {
        MessageBox.warn(I18nHelper.operationNotSupport(), this.getWindow());
    }

    /**
     * 沿父节点链查找作用域维度
     *
     * @param getter 维度取值函数
     * @return 维度值，未找到时返回null
     */
    private String scopeValue(Function<ShellDBScopeItem, String> getter) {
        TreeItem<?> item = this.getParent();
        while (item != null) {
            if (item instanceof ShellDBScopeItem owner) {
                String value = getter.apply(owner);
                if (value != null) {
                    return value;
                }
            }
            item = item.getParent();
        }
        return null;
    }

    // 旧实现：三个方法各自沿父链按具体基类（ShellDBDatabaseTreeItem / ShellDBSchemaTreeItem）
    // 与标记接口分别判定，已由上面的 scopeValue 统一，原文注释保留待清理
//    public String scopeName() {
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBScopeItem owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }
//
//    public String dbName() {
//        //        return this.scopeName();
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBDatabaseTreeItem<?, ?, ?, ?> owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            // 无独立数据库节点时（如 H2 单库多模式）由标记接口提供库名称
//            if (item != this && item instanceof ShellDBDatabaseScopeItem owner) {
//                String scope = owner.databaseName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }
//
//    public String schema() {
//        //        return this.scopeName();
//        RichTreeItem<?> item = this;
//        while (item != null) {
//            // 自身即作用域节点时由子类覆写提供名称，此处跳过以避免递归调用
//            if (item != this && item instanceof ShellDBSchemaTreeItem<?, ?, ?, ?> owner) {
//                String scope = owner.scopeName();
//                if (scope != null) {
//                    return scope;
//                }
//            }
//            TreeItem<?> parent = item.getParent();
//            item = parent instanceof RichTreeItem<?> value ? value : null;
//        }
//        return null;
//    }

    /**
     * 查找指定类型的子节点
     *
     * @param type 子节点类型
     * @param <T>  子节点类型
     * @return 子节点，未找到时返回null
     */
    @SuppressWarnings("unchecked")
    public <T> T child(Class<T> type) {
        for (RichTreeItem<?> item : this.richChildren()) {
            if (type.isInstance(item)) {
                return (T) item;
            }
        }
        return null;
    }

    /**
     * 数据库新增后的处理
     * <p>
     * 库维度新增只发生在连接根节点上，默认按其名称挂载库节点；
     * 无库层级的方言（H2、SQLite 等）{@link #addDatabase(String)} 为空实现，因此天然无副作用。
     *
     * @param database 数据库对象
     */
    public void databaseAdded(DBDatabase database) {
        if (database != null) {
            this.addDatabase(database.getName());
        }
    }

    /**
     * 数据库更新后的处理
     * <p>
     * 库属性（字符集、排序规则、备注等）变更后，节点使用的值对象已同步更新，
     * 此处只需刷新对应库节点的展示。
     *
     * @param database 数据库对象
     */
    public void databaseUpdated(DBDatabase database) {
        if (database == null) {
            return;
        }
        for (TreeItem<?> child : this.unfilteredChildren()) {
            if (child instanceof ShellDBTreeItem<?, ?> item && item instanceof ShellDBScopeItem scope
                    && StringUtil.equals(scope.scopeName(), database.getName())) {
                item.refresh();
                return;
            }
        }
    }

    /**
     * 新增库节点
     * <p>
     * 方言钩子：有库层级的方言按名称挂载库节点，无库层级的方言保持空实现。
     *
     * @param databaseName 数据库名称
     */
    public void addDatabase(String databaseName) {
    }

    /**
     * 创建方言的序列模型
     * <p>
     * 各方言的序列实现类不同，由库节点或模式节点提供；不支持序列的方言返回 null。
     *
     * @return 序列模型
     */
    public DBSequence newSequence() {
        return null;
    }

    /**
     * 创建方言的函数模型
     * <p>
     * 各方言的函数实现类不同，由库节点或模式节点提供；不支持持久化函数的方言返回 null。
     *
     * @return 函数模型
     */
    public DBFunction newFunction() {
        return null;
    }

    /**
     * 创建方言的过程模型
     * <p>
     * 各方言的过程实现类不同，由库节点或模式节点提供；不支持过程的方言返回 null。
     *
     * @return 过程模型
     */
    public DBProcedure newProcedure() {
        return null;
    }

    /**
     * 创建方言例程参数对象
     */
    @Override
    public DBRoutineParam newRoutineParam(boolean functionParam) {
        return switch (this.getDialect()) {
            case MYSQL -> new MysqlRoutineParam();
            case MARIADB -> new MariadbRoutineParam();
            case POSTGRESQL -> new PostgresqlRoutineParam();
            case ORACLE -> new OracleRoutineParam();
            case SQLSERVER -> new SqlServerRoutineParam();
            case DB2 -> new Db2RoutineParam();
            case DAMENG -> new DamengRoutineParam();
            default -> throw new UnsupportedOperationException("Routine param not supported by " + this.getDialect());
        };
    }

    /**
     * 初始化方言例程参数（函数参数标志与客户端绑定）
     */
    @Override
    public void initRoutineParam(DBRoutineParam param, boolean functionParam) {
        if (param instanceof MysqlRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((cn.oyzh.easyshell.mysql.ShellMysqlClient) this.client());
        } else if (param instanceof MariadbRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((cn.oyzh.easyshell.mariadb.ShellMariadbClient) this.client());
        } else if (param instanceof SqlServerRoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((cn.oyzh.easyshell.sqlserver.ShellSqlServerClient) this.client());
        } else if (param instanceof Db2RoutineParam p) {
            p.setFunctionParam(functionParam);
            p.setDbClient((cn.oyzh.easyshell.db2.ShellDb2Client) this.client());
        } else if (param instanceof PostgresqlRoutineParam p) {
            p.setDbClient((cn.oyzh.easyshell.postgresql.ShellPostgresqlClient) this.client());
        } else if (param instanceof OracleRoutineParam p) {
            p.setDbClient((cn.oyzh.easyshell.oracle.ShellOracleClient) this.client());
        } else if (param instanceof DamengRoutineParam p) {
            p.setDbClient((cn.oyzh.easyshell.dameng.ShellDamengClient) this.client());
        }
    }

    /**
     * 读取函数返回值参数（反射访问方言函数模型的 getReturnParam）
     */
    @Override
    public DBRoutineParam getReturnParam(DBFunction function) {
        try {
            Object value = function.getClass().getMethod("getReturnParam").invoke(function);
            return value instanceof DBRoutineParam p ? p : null;
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 写入函数返回值参数（反射访问方言函数模型的 setReturnParam）
     */
    @Override
    public void setReturnParam(DBFunction function, DBRoutineParam returnParam) {
        try {
            java.lang.reflect.Method method = null;
            for (java.lang.reflect.Method m : function.getClass().getMethods()) {
                if (m.getName().equals("setReturnParam") && m.getParameterCount() == 1) {
                    method = m;
                    break;
                }
            }
            if (method != null) {
                method.invoke(function, returnParam);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * 方言函数高级面板路径（无高级特性的方言返回 null）
     */
    @Override
    public String functionAdvancedFxml() {
        return switch (this.getDialect()) {
            case MYSQL -> "/tabs/mysql/function/shellMysqlFunctionAdvanced.fxml";
            case MARIADB -> "/tabs/mariadb/function/shellMariadbFunctionAdvanced.fxml";
            case POSTGRESQL -> "/tabs/postgresql/function/shellPostgresqlFunctionAdvanced.fxml";
            case ORACLE -> "/tabs/oracle/function/shellOracleFunctionAdvanced.fxml";
            case SQLSERVER -> "/tabs/sqlserver/function/shellSqlServerFunctionAdvanced.fxml";
            case DB2 -> "/tabs/db2/function/shellDb2FunctionAdvanced.fxml";
            case DAMENG -> "/tabs/dameng/function/shellDamengFunctionAdvanced.fxml";
            default -> null;
        };
    }

    /**
     * 方言过程高级面板路径（无高级特性的方言返回 null）
     */
    @Override
    public String procedureAdvancedFxml() {
        return switch (this.getDialect()) {
            case MYSQL -> "/tabs/mysql/procedure/shellMysqlProcedureAdvanced.fxml";
            case MARIADB -> "/tabs/mariadb/procedure/shellMariadbProcedureAdvanced.fxml";
            case POSTGRESQL -> "/tabs/postgresql/procedure/shellPostgresqlProcedureAdvanced.fxml";
            case ORACLE -> "/tabs/oracle/procedure/shellOracleProcedureAdvanced.fxml";
            case SQLSERVER -> "/tabs/sqlserver/procedure/shellSqlServerProcedureAdvanced.fxml";
            case DB2 -> "/tabs/db2/procedure/shellDb2ProcedureAdvanced.fxml";
            case DAMENG -> "/tabs/dameng/procedure/shellDamengProcedureAdvanced.fxml";
            default -> null;
        };
    }

    /**
     * 创建方言的表模型
     * <p>
     * 各方言的表实现类不同，由库节点、模式节点或根节点提供，
     * 表分组据此生成「新建表」的空白对象，避免把模型类硬编码进公共层。
     *
     * @return 表模型
     */
    public DBTable newTable() {
        return null;
    }

    /**
     * 创建方言的视图模型
     * <p>
     * 各方言的视图实现类不同，由库节点、模式节点或根节点提供，
     * 视图分组据此生成「新建视图」的空白对象。
     *
     * @return 视图模型
     */
    public DBView newView() {
        return null;
    }

    /**
     * 创建表节点
     * <p>
     * 表分组不再各自声明方言节点类型，由所属作用域节点回答「用哪个表节点类」，
     * 这样分组本身可以做成全方言共用的单一实现。
     *
     * @param table 表对象
     * @return 表节点
     */
    public ShellDBTableTreeItem<?, ?, C, ?> newTableNode(DBTable table) {
        return null;
    }

    /**
     * 创建视图节点
     * <p>
     * 与 {@link #newTableNode(DBTable)} 同一约定，由所属作用域节点回答视图节点类型。
     *
     * @param view 视图对象
     * @return 视图节点
     */
    public ShellDBViewTreeItem<?, ?, C, ?> newViewNode(DBView view) {
        return null;
    }

    /**
     * 获取用户名
     * <p>
     * 库节点与模式节点都需要展示连接用户，统一在基类提供。
     *
     * @return 用户名
     */
    public String userName() {
        ShellConnect connect = this.connect();
        return connect == null ? null : connect.getUser();
    }

    // ===== 分组子节点 =====
    //
    // 库节点与模式节点的分组形态一致，只是分组集合不同（由 createGroupNodes 声明）。
    // 分组查找统一放在基类：分组类已全部收敛为公共实现，方言不再各写一份子类，
    // 因此这里可以直接返回带客户端泛型的节点，调用方无需再强转。

    /**
     * 获取表分组子节点
     *
     * @return 表分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBTablesTreeItem<C> getTableTypeChild() {
        return this.child(ShellDBTablesTreeItem.class);
    }

    /**
     * 获取视图分组子节点
     *
     * @return 视图分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBViewsTreeItem<C> getViewTypeChild() {
        return this.child(ShellDBViewsTreeItem.class);
    }

    /**
     * 获取函数分组子节点
     *
     * @return 函数分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBFunctionsTreeItem<C> getFunctionTypeChild() {
        return this.child(ShellDBFunctionsTreeItem.class);
    }

    /**
     * 获取过程分组子节点
     * <p>
     * H2 的过程分组与函数分组共用同一父类型，因此这里只保证返回树节点。
     *
     * @return 过程分组子节点
     */
    public RichTreeItem<?> getProcedureTypeChild() {
        return this.child(ShellDBProceduresTreeItem.class);
    }

    /**
     * 获取序列分组子节点
     *
     * @return 序列分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBSequencesTreeItem<C> getSequenceTypeChild() {
        return this.child(ShellDBSequencesTreeItem.class);
    }

    /**
     * 获取事件分组子节点
     *
     * @return 事件分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBEventsTreeItem<C> getEventTypeChild() {
        return this.child(ShellDBEventsTreeItem.class);
    }

    /**
     * 获取查询分组子节点
     *
     * @return 查询分组子节点
     */
    @SuppressWarnings("unchecked")
    public ShellDBQueriesTreeItem<C> getQueryTypeChild() {
        return this.child(ShellDBQueriesTreeItem.class);
    }

    /**
     * 获取索引分组子节点
     *
     * @return 索引分组子节点
     */
    public ShellDBIndexesTreeItem getIndexTypeChild() {
        return this.child(ShellDBIndexesTreeItem.class);
    }

    /**
     * 获取触发器分组子节点
     *
     * @return 触发器分组子节点
     */
    public ShellDBTriggersTreeItem getTriggerTypeChild() {
        return this.child(ShellDBTriggersTreeItem.class);
    }

    /**
     * 获取类型分组子节点
     *
     * @return 类型分组子节点
     */
    public ShellDBTypesTreeItem getTypeListChild() {
        return this.child(ShellDBTypesTreeItem.class);
    }

    /**
     * 从分组节点下收集指定类型的子节点
     *
     * @param group 分组节点
     * @param type  子节点类型
     * @param <T>   子节点类型
     * @return 子节点列表
     */
    protected <T> List<T> childItems(Object group, Class<T> type) {
        List<T> list = new ArrayList<>();
        if (!(group instanceof RichTreeItem<?> item)) {
            return list;
        }
        for (var child : item.richChildren()) {
            if (type.isInstance(child)) {
                list.add(type.cast(child));
            }
        }
        return list;
    }

    /**
     * 获取表节点列表
     *
     * @return 表节点列表
     */
    public List<?> getTableChild() {
        return this.childItems(this.getTableTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取视图节点列表
     *
     * @return 视图节点列表
     */
    public List<?> getViewChild() {
        return this.childItems(this.getViewTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取函数节点列表
     *
     * @return 函数节点列表
     */
    public List<?> getFunctionChild() {
        return this.childItems(this.getFunctionTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取过程节点列表
     *
     * @return 过程节点列表
     */
    public List<?> getProcedureChild() {
        return this.childItems(this.getProcedureTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取事件节点列表
     *
     * @return 事件节点列表
     */
    public List<?> getEventChild() {
        return this.childItems(this.getEventTypeChild(), ShellDBTreeItem.class);
    }

    /**
     * 获取索引节点列表
     *
     * @return 索引节点列表
     */
    public List<ShellDBIndexTreeItem> getIndexChild() {
        return this.childItems(this.getIndexTypeChild(), ShellDBIndexTreeItem.class);
    }

    /**
     * 获取所属作用域节点
     *
     * @param <S> 作用域节点类型
     * @return 作用域节点
     */
    @SuppressWarnings("unchecked")
    public <S extends ShellDBTreeItem<?, C>> S scopeItem() {
        TreeItem<?> item = this.getParent();
        while (item != null) {
            if (item instanceof ShellDBScopeItem) {
                return (S) item;
            }
            item = item.getParent();
        }
        return null;
    }
}
