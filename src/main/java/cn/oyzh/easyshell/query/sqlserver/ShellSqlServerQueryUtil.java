package cn.oyzh.easyshell.query.sqlserver;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.SqlServerDataAdapter;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.sqlserver.object.SqlServerFunction;
import cn.oyzh.easyshell.sqlserver.object.SqlServerProcedure;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSchema;
import cn.oyzh.easyshell.sqlserver.object.SqlServerSequence;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * SqlServer查询工具类
 * <p>
 * 补全索引以当前「库+模式」作用域为采集范围：仅加载当前库、当前模式下的对象，
 * 不再加载其他库与模式的数据。三级结构下不展示库列表，仅展示模式列表。
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellSqlServerQueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellSqlServerQueryUtil() {
    }

    /**
     * 补全索引
     */
    private static final ShellQueryIndexes<SqlServerSchema, SqlServerTable, SqlServerView, SqlServerFunction, SqlServerProcedure, SqlServerSequence, Object> INDEXES = new ShellQueryIndexes<>();

    /**
     * 获取模式列表
     *
     * @return 模式列表
     */
    public static List<SqlServerSchema> getSchemas(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<SqlServerTable> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<SqlServerView> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<SqlServerFunction> getFunctions(String connectId, String scope) {
        return INDEXES.index(connectId).functions(scope);
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<SqlServerProcedure> getProcedures(String connectId, String scope) {
        return INDEXES.index(connectId).procedures(scope);
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public static List<SqlServerSequence> getSequences(String connectId, String scope) {
        return INDEXES.index(connectId).sequences(scope);
    }

    /**
     * 字段列表
     */
    private static final List<SqlServerColumn> DB_COLUMNS = new CopyOnWriteArrayList<>();

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<SqlServerColumn> getColumns() {
        return DB_COLUMNS;
    }

    /**
     * 更新索引
     * <p>
     * 以连接默认的「库+模式」作用域加载索引。
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String scope = new SqlServerDataAdapter().defaultScope(client);
        useScope(client, scope);
    }

    /**
     * 切换索引作用域并加载
     * <p>
     * 仅加载当前库、当前模式下的对象，已加载过的作用域不会重复加载。
     *
     * @param client 客户端
     * @param scope  作用域名称，格式为「库.模式」
     */
    public static void useScope(ShellSqlServerClient client, String scope) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex.Scope<SqlServerTable, SqlServerView, SqlServerFunction,
                SqlServerProcedure, SqlServerSequence, Object> index = connectionIndex(client).use(scope);
        // CAS 占用加载任务：加载是异步的，期间 isLoaded 恒为 false，
        // 不能用 isLoaded 判重，否则快速输入会堆积大量 loadScope 线程打满连接池
        if (!index.tryBeginLoad()) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                loadScope(client, scope, index);
            } finally {
                index.endLoad();
            }
        });
    }

    /**
     * 刷新查询索引。
     *
     * @param client 客户端
     */
    public static void refreshIndex(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String scope = connectionIndex(client).currentScope();
        ShellQueryIndex.Scope<SqlServerTable, SqlServerView, SqlServerFunction,
                SqlServerProcedure, SqlServerSequence, Object> index = connectionIndex(client).use(scope);
        ThreadUtil.start(() -> loadScope(client, scope, index));
        // SQL DDL 可能作用于其它库/模式：当前作用域已全量刷新，其余作用域失效，
        // 下次激活时重新拉取，避免补全读到变更前的旧数据（对象「不出现」）
        invalidateOtherScopes(client);
    }

    /**
     * 刷新模式索引。
     *
     * @param client 客户端
     */
    public static void refreshSchemas(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = SqlServerDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                List<SqlServerSchema> schemas = client.selectSchemas(database);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).databases().clear();
                connectionIndex(client).databases().addAll(schemas);
                connectionIndex(client).setDatabasesLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Refresh sqlserver schema query index failed", client, ex);
            }
        });
    }

    /**
     * 失效其它作用域的索引
     * <p>
     * 变更事件不保证携带作用域，当前作用域由各族 refreshXxx 精确刷新，
     * 其余作用域清空并标记未加载，下次激活时重新拉取。
     *
     * @param client 客户端
     */
    public static void invalidateOtherScopes(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        connectionIndex(client).invalidateOtherScopes();
    }

    /**
     * 刷新表索引。
     *
     * @param client 客户端
     */
    public static void refreshTables(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = SqlServerDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(client, connectionIndex(client).currentScope());
                List<SqlServerTable> tables = new CopyOnWriteArrayList<>();
                for (ShellSqlServerQueryObject object : client.selectQueryObjects(database, schema)) {
                    if ("U".equals(object.type())) {
                        tables.add(toTable(object));
                    }
                }
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).tables().clear();
                connectionIndex(client).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh sqlserver table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = SqlServerDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(client, connectionIndex(client).currentScope());
                List<SqlServerView> views = new CopyOnWriteArrayList<>();
                for (ShellSqlServerQueryObject object : client.selectQueryObjects(database, schema)) {
                    if ("V".equals(object.type())) {
                        views.add(toView(object));
                    }
                }
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).views().clear();
                connectionIndex(client).views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh sqlserver view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = SqlServerDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(client, connectionIndex(client).currentScope());
                List<SqlServerFunction> functions = new CopyOnWriteArrayList<>();
                for (ShellSqlServerQueryObject object : client.selectQueryObjects(database, schema)) {
                    switch (object.type()) {
                        case "FN", "IF", "TF", "FS", "FT", "AF" -> functions.add(toFunction(object));
                        default -> {
                        }
                    }
                }
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).functions().clear();
                connectionIndex(client).functions().addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh sqlserver function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = SqlServerDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(client, connectionIndex(client).currentScope());
                List<SqlServerProcedure> procedures = new CopyOnWriteArrayList<>();
                for (ShellSqlServerQueryObject object : client.selectQueryObjects(database, schema)) {
                    if ("P".equals(object.type())) {
                        procedures.add(toProcedure(object));
                    }
                }
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).procedures().clear();
                connectionIndex(client).procedures().addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh sqlserver procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新序列索引。
     *
     * @param client 客户端
     */
    public static void refreshSequences(ShellSqlServerClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = SqlServerDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(client, connectionIndex(client).currentScope());
                List<SqlServerSequence> sequences = client.selectSequencesSimple(database, schema);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).sequences().clear();
                connectionIndex(client).sequences().addAll(sequences);
            } catch (Exception ex) {
                logRefreshError("Refresh sqlserver sequence query index failed", client, ex);
            }
        });
    }

    /**
     * 加载作用域下的索引数据
     *
     * @param client 客户端
     * @param scope  作用域名称，格式为「库.模式」
     * @param index  作用域索引
     */
    private static void loadScope(ShellSqlServerClient client, String scope,
                                  ShellQueryIndex.Scope<SqlServerTable, SqlServerView, SqlServerFunction,
                                          SqlServerProcedure, SqlServerSequence, Object> index) {
        try {
            String database = SqlServerDataAdapter.scopeDatabase(scope);
            String schema = scopeSchema(client, scope);
            List<SqlServerTable> tables = new CopyOnWriteArrayList<>();
            List<SqlServerView> views = new CopyOnWriteArrayList<>();
            List<SqlServerFunction> functions = new CopyOnWriteArrayList<>();
            List<SqlServerProcedure> procedures = new CopyOnWriteArrayList<>();
            for (ShellSqlServerQueryObject object : client.selectQueryObjects(database, schema)) {
                switch (object.type()) {
                    case "U" -> tables.add(toTable(object));
                    case "V" -> views.add(toView(object));
                    case "FN", "IF", "TF", "FS", "FT", "AF" -> functions.add(toFunction(object));
                    case "P" -> procedures.add(toProcedure(object));
                    default -> {
                    }
                }
            }
            List<SqlServerSequence> sequences = client.selectSequencesSimple(database, schema);
            List<SqlServerSchema> schemas = client.selectSchemas(database);
            if (!isAvailable(client)) {
                return;
            }
            index.clear();
            index.tables().addAll(tables);
            index.views().addAll(views);
            index.functions().addAll(functions);
            index.procedures().addAll(procedures);
            index.sequences().addAll(sequences);
            index.setLoaded(true);
            // 模式列表跟随当前库
            connectionIndex(client).databases().clear();
            connectionIndex(client).databases().addAll(schemas);
            connectionIndex(client).setDatabasesLoaded(true);
        } catch (Exception ex) {
            logRefreshError("Update sqlserver query index failed", client, ex);
        }
    }

    /**
     * 转换为表
     *
     * @param object 对象
     * @return 处理结果
     */
    private static SqlServerTable toTable(ShellSqlServerQueryObject object) {
        SqlServerTable table = new SqlServerTable();
        table.setSchema(object.schema());
        table.setName(object.name());
        return table;
    }

    /**
     * 转换为视图
     *
     * @param object 对象
     * @return 处理结果
     */
    private static SqlServerView toView(ShellSqlServerQueryObject object) {
        SqlServerView view = new SqlServerView();
        view.setSchema(object.schema());
        view.setName(object.name());
        return view;
    }

    /**
     * 转换为Function
     *
     * @param object 对象
     * @return 处理结果
     */
    private static SqlServerFunction toFunction(ShellSqlServerQueryObject object) {
        SqlServerFunction function = new SqlServerFunction();
        function.setSchema(object.schema());
        function.setName(object.name());
        return function;
    }

    /**
     * 转换为Procedure
     *
     * @param object 对象
     * @return 处理结果
     */
    private static SqlServerProcedure toProcedure(ShellSqlServerQueryObject object) {
        SqlServerProcedure procedure = new SqlServerProcedure();
        procedure.setSchema(object.schema());
        procedure.setName(object.name());
        return procedure;
    }

    /**
     * 解析作用域中的模式名称
     * <p>
     * 作用域未指定模式时取默认模式，避免加载空模式。
     *
     * @param client 客户端
     * @param scope  作用域名称
     * @return 模式名称
     */
    private static String scopeSchema(ShellSqlServerClient client, String scope) {
        String schema = SqlServerDataAdapter.scopeSchema(scope);
        if (StringUtil.isBlank(schema)) {
            return defaultSchema(client, SqlServerDataAdapter.scopeDatabase(scope));
        }
        return schema;
    }

    /**
     * 获取默认模式
     *
     * @param client   客户端
     * @param database 数据库名称
     * @return 模式名称
     */
    private static String defaultSchema(ShellSqlServerClient client, String database) {
        try {
            for (SqlServerSchema schema : client.selectSchemas(database)) {
                if ("dbo".equalsIgnoreCase(schema.getName())) {
                    return schema.getName();
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Resolve sqlserver default schema failed");
        }
        return "dbo";
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<SqlServerSchema, SqlServerTable, SqlServerView, SqlServerFunction, SqlServerProcedure, SqlServerSequence, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    /**
     * 获取连接索引
     *
     * @param client 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<SqlServerSchema, SqlServerTable, SqlServerView, SqlServerFunction, SqlServerProcedure, SqlServerSequence, Object> connectionIndex(ShellSqlServerClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellSqlServerClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
