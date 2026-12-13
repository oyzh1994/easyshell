package cn.oyzh.easyshell.query.dameng;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
import cn.oyzh.easyshell.dameng.object.DamengFunction;
import cn.oyzh.easyshell.dameng.object.DamengProcedure;
import cn.oyzh.easyshell.dameng.object.DamengSchema;
import cn.oyzh.easyshell.dameng.object.DamengSequence;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Dameng查询工具类
 * <p>
 * 补全索引以当前模式为采集范围：仅加载当前模式下的对象，不再加载其他模式的数据。
 * 两层结构下展示模式列表，不展示库列表。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDamengQueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDamengQueryUtil() {
    }

    /**
     * 补全索引
     */
    private static final ShellQueryIndexes<DamengSchema, DamengTable, DamengView, DamengFunction, DamengProcedure, DamengSequence, Object> INDEXES = new ShellQueryIndexes<>();

    /**
     * 获取模式列表
     *
     * @return 模式列表
     */
    public static List<DamengSchema> getSchemas(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<DamengTable> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<DamengView> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<DamengFunction> getFunctions(String connectId, String scope) {
        return INDEXES.index(connectId).functions(scope);
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<DamengProcedure> getProcedures(String connectId, String scope) {
        return INDEXES.index(connectId).procedures(scope);
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public static List<DamengSequence> getSequences(String connectId, String scope) {
        return INDEXES.index(connectId).sequences(scope);
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<DamengColumn> getColumns() {
        return List.of();
    }

    /**
     * 更新索引
     * <p>
     * Dameng的库由连接固定，模式由查询页确定，因此连接建立时仅刷新模式列表。
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        refreshSchemas(client);
    }

    /**
     * 切换索引作用域并加载
     * <p>
     * 仅加载当前模式下的对象，已加载过的作用域不会重复加载。
     *
     * @param client 客户端
     * @param schema 模式名称
     */
    public static void useScope(ShellDamengClient client, String schema) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<DamengSchema, DamengTable, DamengView, DamengFunction,
                DamengProcedure, DamengSequence, Object> index = connectionIndex(client);
        // 模式列表属于连接级数据，首次激活作用域时惰性加载；CAS 防止连续按键重复发起
        if (index.tryBeginDatabasesLoad()) {
            refreshSchemas(client, index);
        }
        ShellQueryIndex.Scope<DamengTable, DamengView, DamengFunction,
                DamengProcedure, DamengSequence, Object> scopeIndex = index.use(schema);
        // CAS 占用加载任务：加载是异步的，期间 isLoaded 恒为 false，
        // 不能用 isLoaded 判重，否则快速输入会堆积大量 loadScope 线程打满连接池
        if (!scopeIndex.tryBeginLoad()) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                loadScope(client, schema, scopeIndex);
            } finally {
                scopeIndex.endLoad();
            }
        });
    }

    /**
     * 刷新查询索引。
     *
     * @param client 客户端
     */
    public static void refreshIndex(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String schema = connectionIndex(client).currentScope();
        ShellQueryIndex.Scope<DamengTable, DamengView, DamengFunction,
                DamengProcedure, DamengSequence, Object> index = connectionIndex(client).use(schema);
        ThreadUtil.start(() -> loadScope(client, schema, index));
        // SQL DDL 可能作用于其它库/模式：当前作用域已全量刷新，其余作用域失效，
        // 下次激活时重新拉取，避免补全读到变更前的旧数据（对象「不出现」）
        invalidateOtherScopes(client);
    }

    /**
     * 刷新模式索引。
     *
     * @param client 客户端
     */
    public static void refreshSchemas(ShellDamengClient client) {
        ShellQueryIndex<DamengSchema, DamengTable, DamengView, DamengFunction,
                DamengProcedure, DamengSequence, Object> index = connectionIndex(client);
        if (isAvailable(client) && index.tryBeginDatabasesLoad()) {
            refreshSchemas(client, index);
        }
    }

    /**
     * 刷新模式索引（调用方已通过 {@link ShellQueryIndex#tryBeginDatabasesLoad()} 占用加载任务）
     *
     * @param client 客户端
     * @param index  连接索引
     */
    private static void refreshSchemas(ShellDamengClient client,
                                       ShellQueryIndex<DamengSchema, DamengTable, DamengView, DamengFunction,
                                               DamengProcedure, DamengSequence, Object> index) {
        ThreadUtil.start(() -> {
            try {
                List<DamengSchema> schemas = client.selectSchemas();
                if (!isAvailable(client)) {
                    return;
                }
                index.databases().clear();
                index.databases().addAll(schemas);
                index.setDatabasesLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Refresh dameng schema query index failed", client, ex);
            } finally {
                index.endDatabasesLoad();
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
    public static void invalidateOtherScopes(ShellDamengClient client) {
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
    public static void refreshTables(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<DamengTable> tables = client.selectTablesSimple(connectionIndex(client).currentScope(), null);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).tables().clear();
                connectionIndex(client).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh dameng table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<DamengView> views = client.selectViewsSimple(connectionIndex(client).currentScope(), null);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).views().clear();
                connectionIndex(client).views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh dameng view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<DamengFunction> functions = client.selectFunctionsSimple(null, connectionIndex(client).currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).functions().clear();
                connectionIndex(client).functions().addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh dameng function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<DamengProcedure> procedures = client.selectProceduresSimple(null, connectionIndex(client).currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).procedures().clear();
                connectionIndex(client).procedures().addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh dameng procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新序列索引。
     *
     * @param client 客户端
     */
    public static void refreshSequences(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<DamengSequence> sequences = client.<DamengSequence>selectSequencesSimple(null, connectionIndex(client).currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).sequences().clear();
                connectionIndex(client).sequences().addAll(sequences);
            } catch (Exception ex) {
                logRefreshError("Refresh dameng sequence query index failed", client, ex);
            }
        });
    }

    /**
     * 加载作用域下的索引数据
     *
     * @param client 客户端
     * @param schema 模式名称
     * @param index  作用域索引
     */
    private static void loadScope(ShellDamengClient client, String schema,
                                  ShellQueryIndex.Scope<DamengTable, DamengView, DamengFunction,
                                          DamengProcedure, DamengSequence, Object> index) {
        try {
            List<DamengTable> tables = client.selectTablesSimple(null, schema);
            List<DamengView> views = client.selectViewsSimple(null, schema);
            List<DamengFunction> functions = client.selectFunctionsSimple(null, schema);
            List<DamengProcedure> procedures = client.selectProceduresSimple(null, schema);
            List<DamengSequence> sequences = client.selectSequencesSimple(null, schema);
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
        } catch (Exception ex) {
            logRefreshError("Update dameng query index failed", client, ex);
        }
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<DamengSchema, DamengTable, DamengView, DamengFunction, DamengProcedure, DamengSequence, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    /**
     * 获取连接索引
     *
     * @param client 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<DamengSchema, DamengTable, DamengView, DamengFunction, DamengProcedure, DamengSequence, Object> connectionIndex(ShellDamengClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellDamengClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
