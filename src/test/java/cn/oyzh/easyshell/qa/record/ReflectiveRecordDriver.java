package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.trees.db.group.ShellDBTablesTreeItem;
import cn.oyzh.easyshell.trees.db.group.ShellDBViewsTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * 通过真实树节点构造 target 的通用记录页适配器。
 *
 * <p>SQLServer/DB2/达梦/Oracle 的树节点命名与构造方式一致，仅包名前缀和是否有库层级不同；
 * 用反射按方言解析具体类，避免四份重复代码。构造失败会直接抛错，不会静默退化成假 target。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class ReflectiveRecordDriver extends AbstractSqlRecordDriver {

    private final String id;
    private final String packageName;
    private final String classPrefix;
    private final String filterClassName;
    private final String autoIncrementDdl;
    private final boolean hasDatabaseLevel;
    private final DialectProfile profile;
    private RichTreeView treeView;
    private RichTreeItem<?> scopeItem;

    public ReflectiveRecordDriver(String id, DBDialect dialect, DBClient client,
                                  String database, String schema, String quote,
                                  String packageName, String classPrefix,
                                  String filterClassName, String autoIncrementDdl,
                                  boolean hasDatabaseLevel, DialectProfile profile) {
        super(id, dialect, client, database, schema, quote);
        this.id = id;
        this.packageName = packageName;
        this.classPrefix = classPrefix;
        this.filterClassName = filterClassName;
        this.autoIncrementDdl = autoIncrementDdl;
        this.hasDatabaseLevel = hasDatabaseLevel;
        this.profile = profile;
    }

    @Override
    public String id() {
        return this.id;
    }

    private void ensureTree() {
        if (this.treeView != null) {
            return;
        }
        RecordFx.onFx(() -> {
            try {
                treeView = (RichTreeView) treeClass().getDeclaredConstructor().newInstance();
                // 具体树视图的 setClient 形参是方言客户端类型，按方法名反射调用。
                java.lang.reflect.Method setClient = java.util.Arrays.stream(treeView.getClass().getMethods())
                        .filter(m -> "setClient".equals(m.getName()) && m.getParameterCount() == 1)
                        .findFirst().orElseThrow();
                setClient.invoke(treeView, this.client);
                RichTreeItem<?> parent = treeView.root();
                if (this.hasDatabaseLevel) {
                    Object dbObject = object("Database").getDeclaredConstructor().newInstance();
                    set(dbObject, "Name", this.database);
                    RichTreeItem<?> dbItem = treeItem("database", object("Database"), dbObject);
                    parent.addChild(dbItem);
                    parent = dbItem;
                }
                Object schemaObject = object("Schema").getDeclaredConstructor().newInstance();
                if (this.hasDatabaseLevel) {
                    set(schemaObject, "DbName", this.database);
                }
                set(schemaObject, "Name", this.schema);
                RichTreeItem<?> schemaItem = treeItem("schema", object("Schema"), schemaObject);
                parent.addChild(schemaItem);
                scopeItem = schemaItem;
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("构造 " + this.id + " 树节点失败", ex);
            }
            return null;
        });
    }

    @Override
    public ShellRecordTarget tableTarget(String tableName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            try {
                @SuppressWarnings("rawtypes")
                ShellDBTablesTreeItem tables = new ShellDBTablesTreeItem(treeView);
                scopeItem.addChild(tables);
                Object object = object("Table").getDeclaredConstructor().newInstance();
                set(object, "DbName", this.database);
                if (this.hasDatabaseLevel) {
                    set(object, "Schema", this.schema);
                }
                set(object, "Name", tableName);
                RichTreeItem<?> item = treeItem("table", object("Table"), object);
                tables.addChild(item);
                return this.target(item);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("构造表 target 失败: " + tableName, ex);
            }
        });
    }

    @Override
    public ShellRecordTarget viewTarget(String viewName) {
        this.ensureTree();
        return RecordFx.onFx(() -> {
            try {
                @SuppressWarnings("rawtypes")
                ShellDBViewsTreeItem views = new ShellDBViewsTreeItem(treeView);
                scopeItem.addChild(views);
                java.util.List<? extends cn.oyzh.fx.db.view.DBView> loaded =
                        this.client.<cn.oyzh.fx.db.view.DBView>selectViewsSimple(this.database, this.schema);
                cn.oyzh.fx.db.view.DBView loadedView = loaded.stream()
                        .filter(v -> v.getName() != null && v.getName().equalsIgnoreCase(viewName))
                        .findFirst().orElse(null);
                if (loadedView == null) {
                    throw new IllegalStateException(this.id + " 视图不存在: " + viewName);
                }
                RichTreeItem<?> item = treeItem("view", loadedView.getClass(), loadedView);
                views.addChild(item);
                return this.target(item);
            } catch (ReflectiveOperationException ex) {
                throw new IllegalStateException("构造视图 target 失败: " + viewName, ex);
            }
        });
    }

    @Override
    public DBRecordFilter newFilter(DBColumn column, DBCondition condition, Object value) {
        try {
            DBRecordFilter filter = (DBRecordFilter) Class.forName(this.filterClassName)
                    .getDeclaredConstructor().newInstance();
            filter.setColumn(column);
            java.lang.reflect.Method setCondition = filter.getClass().getMethod("setCondition", DBCondition.class);
            setCondition.invoke(filter, condition);
            filter.setValue(value);
            filter.setEnabled(true);
            filter.setJoinSymbol("AND");
            return filter;
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException("构造过滤器失败: " + this.filterClassName, ex);
        }
    }

    @Override
    public String autoIncrementColumnDdl() {
        return this.autoIncrementDdl;
    }

    @Override
    public String stringType(int length) {
        return this.profile.stringType(length);
    }

    @Override
    public String booleanType() {
        return this.profile.booleanType();
    }

    @Override
    public String timestampType() {
        return this.profile.timestampType();
    }

    @Override
    public String bigIntType() {
        return this.profile.bigIntType();
    }

    @Override
    public String primaryKeyColumnDdl() {
        return this.profile.primaryKeyColumnDdl();
    }

    @Override
    public String dateLiteral(String value) {
        return this.profile.dateLiteral(value);
    }

    @Override
    public Object timestampValue(String value) {
        return this.profile.timestampValue(value);
    }

    @Override
    public String generatedColumnDdl(String name, String type, String expression) {
        return this.profile.generatedColumnDdl(name, type, expression);
    }

    @Override
    public boolean supportsExplicitIdentityInsert() {
        return this.profile.supportsExplicitIdentityInsert();
    }

    private Class<?> treeClass() throws ClassNotFoundException {
        return Class.forName("cn.oyzh.easyshell.trees." + this.packageName
                + ".Shell" + this.classPrefix + "TreeView");
    }

    private Class<?> object(String suffix) throws ClassNotFoundException {
        return Class.forName("cn.oyzh.easyshell." + this.packageName + ".object."
                + this.classPrefix + suffix);
    }

    private RichTreeItem<?> treeItem(String folder, Class<?> objectClass, Object object)
            throws ReflectiveOperationException {
        String subPackage = "database".equals(folder) || "schema".equals(folder)
                ? folder : folder;
        String className = "cn.oyzh.easyshell.trees." + this.packageName + "." + subPackage
                + ".Shell" + this.classPrefix + capitalize(folder) + "TreeItem";
        Class<?> itemClass = Class.forName(className);
        Constructor<?> constructor = itemClass.getConstructor(objectClass, RichTreeView.class);
        return (RichTreeItem<?>) constructor.newInstance(object, treeView);
    }

    private static void set(Object object, String property, Object value)
            throws ReflectiveOperationException {
        Method method = object.getClass().getMethod("set" + property, String.class);
        method.invoke(object, value);
    }

    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
