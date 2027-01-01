package cn.oyzh.easyshell.query.cockroachdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.CockroachDBDataAdapter;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBFunction;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBProcedure;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSchema;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSequence;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBView;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * CockroachDB查询工具类
 * <p>
 * 补全索引以当前「库+模式」作用域为采集范围：仅加载当前库、当前模式下的对象，
 * 不再加载其他库与模式的数据。三级结构下不展示库列表，仅展示模式列表。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBQueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellCockroachDBQueryUtil() {
    }

    /**
     * 补全索引
     */
    private static final ShellQueryIndexes<CockroachDBSchema, CockroachDBTable, CockroachDBView, CockroachDBFunction, CockroachDBProcedure, CockroachDBSequence, Object> INDEXES = new ShellQueryIndexes<>();

    /**
     * 获取模式列表
     *
     * @return 模式列表
     */
    public static List<CockroachDBSchema> getSchemas(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<CockroachDBTable> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<CockroachDBView> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<CockroachDBFunction> getFunctions(String connectId, String scope) {
        return INDEXES.index(connectId).functions(scope);
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<CockroachDBProcedure> getProcedures(String connectId, String scope) {
        return INDEXES.index(connectId).procedures(scope);
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public static List<CockroachDBSequence> getSequences(String connectId, String scope) {
        return INDEXES.index(connectId).sequences(scope);
    }

    /**
     * 字段列表
     */
    private static final List<CockroachDBColumn> DB_COLUMNS = new CopyOnWriteArrayList<>();

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<CockroachDBColumn> getColumns() {
        return DB_COLUMNS;
    }

    /**
     * 更新索引
     * <p>
     * 以连接默认的「库+模式」作用域加载索引。
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellCockroachDBClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String scope = new CockroachDBDataAdapter().defaultScope(client);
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
    public static void useScope(ShellCockroachDBClient client, String scope) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex.Scope<CockroachDBTable, CockroachDBView, CockroachDBFunction,
                CockroachDBProcedure, CockroachDBSequence, Object> index = connectionIndex(client).use(scope);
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
    public static void refreshIndex(ShellCockroachDBClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String scope = connectionIndex(client).currentScope();
        ShellQueryIndex.Scope<CockroachDBTable, CockroachDBView, CockroachDBFunction,
                CockroachDBProcedure, CockroachDBSequence, Object> index = connectionIndex(client).use(scope);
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
    public static void refreshSchemas(ShellCockroachDBClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<CockroachDBSchema> schemas = client.selectSchemas(CockroachDBDataAdapter.scopeDatabase(connectionIndex(client).currentScope()));
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).databases().clear();
                connectionIndex(client).databases().addAll(schemas);
                connectionIndex(client).setDatabasesLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Refresh cockroachdb schema query index failed", client, ex);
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
    public static void invalidateOtherScopes(ShellCockroachDBClient client) {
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
    public static void refreshTables(ShellCockroachDBClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String scope = connectionIndex(client).currentScope();
                List<CockroachDBTable> tables = client.selectTablesSimple(
                        CockroachDBDataAdapter.scopeDatabase(scope), scopeSchema(client, scope));
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).tables().clear();
                connectionIndex(client).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh cockroachdb table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellCockroachDBClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String scope = connectionIndex(client).currentScope();
                List<CockroachDBView> views = client.selectViewsSimple(
                        CockroachDBDataAdapter.scopeDatabase(scope), scopeSchema(client, scope));
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).views().clear();
                connectionIndex(client).views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh cockroachdb view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellCockroachDBClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String scope = connectionIndex(client).currentScope();
                List<CockroachDBFunction> functions = client.selectFunctionsSimple(
                        CockroachDBDataAdapter.scopeDatabase(scope), scopeSchema(client, scope));
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).functions().clear();
                connectionIndex(client).functions().addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh cockroachdb function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellCockroachDBClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String scope = connectionIndex(client).currentScope();
                List<CockroachDBProcedure> procedures = client.selectProceduresSimple(
                        CockroachDBDataAdapter.scopeDatabase(scope), scopeSchema(client, scope));
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).procedures().clear();
                connectionIndex(client).procedures().addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh cockroachdb procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新序列索引。
     *
     * @param client 客户端
     */
    public static void refreshSequences(ShellCockroachDBClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String scope = connectionIndex(client).currentScope();
                List<CockroachDBSequence> sequences = client.selectSequencesSimple(
                        CockroachDBDataAdapter.scopeDatabase(scope), scopeSchema(client, scope));
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).sequences().clear();
                connectionIndex(client).sequences().addAll(sequences);
            } catch (Exception ex) {
                logRefreshError("Refresh cockroachdb sequence query index failed", client, ex);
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
    private static void loadScope(ShellCockroachDBClient client, String scope,
                                  ShellQueryIndex.Scope<CockroachDBTable, CockroachDBView, CockroachDBFunction,
                                          CockroachDBProcedure, CockroachDBSequence, Object> index) {
        try {
            String database = CockroachDBDataAdapter.scopeDatabase(scope);
            String schema = scopeSchema(client, scope);
            List<CockroachDBTable> tables = client.selectTablesSimple(database, schema);
            List<CockroachDBView> views = client.selectViewsSimple(database, schema);
            List<CockroachDBFunction> functions = client.selectFunctionsSimple(database, schema);
            List<CockroachDBProcedure> procedures = client.selectProceduresSimple(database, schema);
            List<CockroachDBSequence> sequences = client.selectSequencesSimple(database, schema);
            List<CockroachDBSchema> schemas = client.selectSchemas(database);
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
            logRefreshError("Update cockroachdb query index failed", client, ex);
        }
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
    private static String scopeSchema(ShellCockroachDBClient client, String scope) {
        String schema = CockroachDBDataAdapter.scopeSchema(scope);
        if (StringUtil.isBlank(schema)) {
            return defaultSchema(client, CockroachDBDataAdapter.scopeDatabase(scope));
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
    private static String defaultSchema(ShellCockroachDBClient client, String database) {
        try {
            if (client.existSchema(database, "public")) {
                return "public";
            }
            for (CockroachDBSchema schema : client.selectSchemas(database)) {
                String name = schema.getName();
                if (name != null && !name.startsWith("pg_") && !"information_schema".equals(name)) {
                    return name;
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Resolve cockroachdb default schema failed");
        }
        return "public";
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<CockroachDBSchema, CockroachDBTable, CockroachDBView, CockroachDBFunction, CockroachDBProcedure, CockroachDBSequence, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    /**
     * 获取连接索引
     *
     * @param client 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<CockroachDBSchema, CockroachDBTable, CockroachDBView, CockroachDBFunction, CockroachDBProcedure, CockroachDBSequence, Object> connectionIndex(ShellCockroachDBClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellCockroachDBClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
