package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.object.JdbcSchema;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;

import java.util.ArrayList;
import java.util.List;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * 通用 JDBC 查询补全索引。
 * <p>
 * 标准 JDBC 不固定为某一方言，索引采集全部通过标准 {@code DatabaseMetaData} 完成：
 * 按「库（catalog）+ 模式（schema）」作用域加载表、视图、函数、过程，其余对象不加载。
 * 兼容模式只提供查询补全，不提供方言级对象操作。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class ShellJdbcQueryUtil {

    /**
     * 库与模式的分隔符
     */
    public static final String SCOPE_SEPARATOR = ".";

    /**
     * 补全索引
     */
    private static final ShellQueryIndexes<JdbcSchema, DBTable, DBView, DBFunction, DBProcedure, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    /**
     * 私有构造，禁止实例化
     */
    private ShellJdbcQueryUtil() {
    }

    /**
     * 组合作用域名称
     * <p>
     * 固定以「库.模式」形式表达，缺失维度保留空串，避免仅凭字符串无法区分库与模式。
     *
     * @param database 库名称，可为空
     * @param schema   模式名称，可为空
     * @return 作用域名称
     */
    public static String scopeName(String database, String schema) {
        return (database == null ? "" : database) + SCOPE_SEPARATOR + (schema == null ? "" : schema);
    }

    /**
     * 解析作用域中的库名称
     *
     * @param scope 作用域名称
     * @return 库名称，无库维度时返回 null
     */
    public static String scopeDatabase(String scope) {
        if (scope == null) {
            return null;
        }
        int index = scope.indexOf(SCOPE_SEPARATOR);
        if (index < 0) {
            return scope.isBlank() ? null : scope;
        }
        String database = scope.substring(0, index);
        return database.isBlank() ? null : database;
    }

    /**
     * 解析作用域中的模式名称
     *
     * @param scope 作用域名称
     * @return 模式名称，无模式维度时返回 null
     */
    public static String scopeSchema(String scope) {
        if (scope == null) {
            return null;
        }
        int index = scope.indexOf(SCOPE_SEPARATOR);
        if (index < 0) {
            return null;
        }
        String schema = scope.substring(index + 1);
        return schema.isBlank() ? null : schema;
    }

    /**
     * 获取模式列表
     *
     * @param connectId 连接标识
     * @return 模式列表
     */
    public static List<JdbcSchema> getSchemas(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    /**
     * 获取表列表
     *
     * @param connectId 连接标识
     * @param scope     作用域名称
     * @return 表列表
     */
    public static List<DBTable> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    /**
     * 获取视图列表
     *
     * @param connectId 连接标识
     * @param scope     作用域名称
     * @return 视图列表
     */
    public static List<DBView> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    /**
     * 获取函数列表
     *
     * @param connectId 连接标识
     * @param scope     作用域名称
     * @return 函数列表
     */
    public static List<DBFunction> getFunctions(String connectId, String scope) {
        return INDEXES.index(connectId).functions(scope);
    }

    /**
     * 获取过程列表
     *
     * @param connectId 连接标识
     * @param scope     作用域名称
     * @return 过程列表
     */
    public static List<DBProcedure> getProcedures(String connectId, String scope) {
        return INDEXES.index(connectId).procedures(scope);
    }

    /**
     * 释放指定连接的索引
     *
     * @param client 客户端
     */
    public static void release(ShellJdbcClient client) {
        if (client != null) {
            INDEXES.release(client.iid());
        }
    }

    /**
     * 激活指定作用域的补全索引
     * <p>
     * 已加载的作用域不重复拉取；加载为异步任务，通过 CAS 防止连续按键重复触发。
     *
     * @param client 客户端
     * @param scope  作用域名称
     */
    public static void activateIndex(ShellJdbcClient client, String scope) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex.Scope<DBTable, DBView, DBFunction, DBProcedure, Object, Object> scopeIndex
                = connectionIndex(client).use(scope);
        if (!scopeIndex.tryBeginLoad()) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                loadScope(client, scope, scopeIndex);
            } finally {
                scopeIndex.endLoad();
            }
        });
    }

    /**
     * 补全索引是否已就绪
     *
     * @param client 客户端
     * @param scope  作用域名称
     * @return 是否就绪
     */
    public static boolean isIndexReady(ShellJdbcClient client, String scope) {
        if (!isAvailable(client)) {
            return true;
        }
        ShellQueryIndex<JdbcSchema, DBTable, DBView, DBFunction, DBProcedure, Object, Object> index
                = connectionIndex(client);
        return index.isDatabasesLoaded() && index.scopeOf(scope).isLoaded();
    }

    /**
     * 刷新指定连接的补全索引
     * <p>
     * 查询页执行 SQL 后调用：当前作用域全量刷新，其余作用域失效，下次激活时重新拉取。
     *
     * @param client 客户端
     */
    public static void refreshIndex(ShellJdbcClient client) {
        if (!isAvailable(client)) {
            return;
        }
        refreshIndex(client, connectionIndex(client).currentScope());
    }

    /**
     * 刷新指定作用域的补全索引
     *
     * @param client 客户端
     * @param scope  作用域名称
     */
    public static void refreshIndex(ShellJdbcClient client, String scope) {
        if (!isAvailable(client) || scope == null) {
            return;
        }
        ShellQueryIndex<JdbcSchema, DBTable, DBView, DBFunction, DBProcedure, Object, Object> index
                = connectionIndex(client);
        ShellQueryIndex.Scope<DBTable, DBView, DBFunction, DBProcedure, Object, Object> scopeIndex
                = index.use(scope);
        ThreadUtil.start(() -> loadScope(client, scope, scopeIndex));
        index.invalidateOtherScopes();
    }

    /**
     * 加载作用域下的索引数据
     *
     * @param client     客户端
     * @param scope      作用域名称
     * @param scopeIndex 作用域索引
     */
    private static void loadScope(ShellJdbcClient client, String scope,
                                  ShellQueryIndex.Scope<DBTable, DBView, DBFunction, DBProcedure, Object, Object> scopeIndex) {
        try {
            String database = scopeDatabase(scope);
            String schema = scopeSchema(scope);
            List<DBTable> tables = client.selectTablesSimple(database, schema);
            List<DBView> views = client.selectViewsSimple(database, schema);
            List<DBFunction> functions = client.selectFunctionsSimple(database, schema);
            List<DBProcedure> procedures = client.selectProceduresSimple(database, schema);
            List<JdbcSchema> schemas = loadSchemas(client, database);
            if (!isAvailable(client)) {
                return;
            }
            scopeIndex.clear();
            scopeIndex.tables().addAll(tables);
            scopeIndex.views().addAll(views);
            scopeIndex.functions().addAll(functions);
            scopeIndex.procedures().addAll(procedures);
            scopeIndex.setLoaded(true);
            // 库（模式）列表属于连接级数据，与作用域一起刷新
            ShellQueryIndex<JdbcSchema, DBTable, DBView, DBFunction, DBProcedure, Object, Object> index
                    = connectionIndex(client);
            index.databases().clear();
            index.databases().addAll(schemas);
            index.setDatabasesLoaded(true);
        } catch (Exception ex) {
            logRefreshError("Update jdbc query index failed", client, ex);
            // 元数据异常时也标记就绪，至少保留关键字补全，避免补全等待超时后完全没有提示
            scopeIndex.setLoaded(true);
            connectionIndex(client).setDatabasesLoaded(true);
        }
    }

    /**
     * 加载库（模式）列表
     * <p>
     * 驱动提供模式层级时返回当前库的模式列表；不提供模式层级时退化为库列表。
     *
     * @param client   客户端
     * @param database 库名称
     * @return 库（模式）列表
     */
    private static List<JdbcSchema> loadSchemas(ShellJdbcClient client, String database) {
        List<JdbcSchema> schemas = new ArrayList<>();
        if (client.supportSchemas()) {
            for (DBSchema schema : client.selectSchemas(database)) {
                if (schema instanceof JdbcSchema jdbcSchema) {
                    schemas.add(jdbcSchema);
                } else if (schema != null && StringUtil.isNotBlank(schema.getName())) {
                    schemas.add(new JdbcSchema(database, schema.getName()));
                }
            }
        } else {
            for (DBDatabase db : client.selectDatabases()) {
                if (db != null && StringUtil.isNotBlank(db.getName())) {
                    schemas.add(new JdbcSchema(null, db.getName()));
                }
            }
        }
        return schemas;
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<JdbcSchema, DBTable, DBView, DBFunction, DBProcedure, Object, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    /**
     * 获取连接索引
     *
     * @param client 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<JdbcSchema, DBTable, DBView, DBFunction, DBProcedure, Object, Object> connectionIndex(ShellJdbcClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录刷新错误
     *
     * @param message 消息
     * @param client  客户端
     * @param ex      异常
     */
    private static void logRefreshError(String message, ShellJdbcClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
