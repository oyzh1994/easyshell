package cn.oyzh.easyshell.query.db2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.db2.object.Db2Function;
import cn.oyzh.easyshell.db2.object.Db2Procedure;
import cn.oyzh.easyshell.db2.object.Db2Schema;
import cn.oyzh.easyshell.db2.object.Db2Sequence;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.db2.object.Db2View;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Db2查询工具类
 * <p>
 * 补全索引以当前模式为采集范围：仅加载当前模式下的对象，不再加载其他模式的数据。
 * 两层结构下展示模式列表，不展示库列表。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2QueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDb2QueryUtil() {
    }

    /**
     * 补全索引
     */
    private static final ShellQueryIndexes<Db2Schema, Db2Table, Db2View, Db2Function, Db2Procedure, Db2Sequence, Object> INDEXES = new ShellQueryIndexes<>();

    /**
     * 获取模式列表
     *
     * @return 模式列表
     */
    public static List<Db2Schema> getSchemas(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<Db2Table> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<Db2View> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<Db2Function> getFunctions(String connectId, String scope) {
        return INDEXES.index(connectId).functions(scope);
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<Db2Procedure> getProcedures(String connectId, String scope) {
        return INDEXES.index(connectId).procedures(scope);
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public static List<Db2Sequence> getSequences(String connectId, String scope) {
        return INDEXES.index(connectId).sequences(scope);
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<Db2Column> getColumns() {
        return List.of();
    }

    /**
     * 更新索引
     * <p>
     * Db2的库由连接固定，模式由查询页确定，因此连接建立时仅刷新模式列表。
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellDb2Client client) {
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
    public static void useScope(ShellDb2Client client, String schema) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<Db2Schema, Db2Table, Db2View, Db2Function,
                Db2Procedure, Db2Sequence, Object> index = connectionIndex(client);
        // 模式列表属于连接级数据，首次激活作用域时惰性加载；CAS 防止连续按键重复发起
        if (index.tryBeginDatabasesLoad()) {
            refreshSchemas(client, index);
        }
        ShellQueryIndex.Scope<Db2Table, Db2View, Db2Function,
                Db2Procedure, Db2Sequence, Object> scopeIndex = index.use(schema);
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
    public static void refreshIndex(ShellDb2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        String schema = connectionIndex(client).currentScope();
        ShellQueryIndex.Scope<Db2Table, Db2View, Db2Function,
                Db2Procedure, Db2Sequence, Object> index = connectionIndex(client).use(schema);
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
    public static void refreshSchemas(ShellDb2Client client) {
        ShellQueryIndex<Db2Schema, Db2Table, Db2View, Db2Function,
                Db2Procedure, Db2Sequence, Object> index = connectionIndex(client);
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
    private static void refreshSchemas(ShellDb2Client client,
                                       ShellQueryIndex<Db2Schema, Db2Table, Db2View, Db2Function,
                                               Db2Procedure, Db2Sequence, Object> index) {
        ThreadUtil.start(() -> {
            try {
                List<Db2Schema> schemas = client.selectSchemas();
                if (!isAvailable(client)) {
                    return;
                }
                index.databases().clear();
                index.databases().addAll(schemas);
                index.setDatabasesLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Refresh db2 schema query index failed", client, ex);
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
    public static void invalidateOtherScopes(ShellDb2Client client) {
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
    public static void refreshTables(ShellDb2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<Db2Table> tables = client.selectTablesSimple(null, connectionIndex(client).currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).tables().clear();
                connectionIndex(client).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh db2 table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellDb2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<Db2View> views = client.selectViewsSimple(null, connectionIndex(client).currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).views().clear();
                connectionIndex(client).views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh db2 view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellDb2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<Db2Function> functions = client.selectFunctionsSimple(connectionIndex(client).currentScope(), connectionIndex(client).currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).functions().clear();
                connectionIndex(client).functions().addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh db2 function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellDb2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<Db2Procedure> procedures = client.selectProceduresSimple(null, connectionIndex(client).currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).procedures().clear();
                connectionIndex(client).procedures().addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh db2 procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新序列索引。
     *
     * @param client 客户端
     */
    public static void refreshSequences(ShellDb2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<Db2Sequence> sequences = client.<Db2Sequence>selectSequencesSimple(connectionIndex(client).currentScope(), connectionIndex(client).currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).sequences().clear();
                connectionIndex(client).sequences().addAll(sequences);
            } catch (Exception ex) {
                logRefreshError("Refresh db2 sequence query index failed", client, ex);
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
    private static void loadScope(ShellDb2Client client, String schema,
                                  ShellQueryIndex.Scope<Db2Table, Db2View, Db2Function,
                                          Db2Procedure, Db2Sequence, Object> index) {
        try {
            List<Db2Table> tables = client.selectTablesSimple(null, schema);
            List<Db2View> views = client.selectViewsSimple(null, schema);
            List<Db2Function> functions = client.selectFunctionsSimple(null, schema);
            List<Db2Procedure> procedures = client.selectProceduresSimple(null, schema);
            List<Db2Sequence> sequences = client.<Db2Sequence>selectSequencesSimple(null, schema);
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
            logRefreshError("Update db2 query index failed", client, ex);
        }
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<Db2Schema, Db2Table, Db2View, Db2Function, Db2Procedure, Db2Sequence, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    /**
     * 获取连接索引
     *
     * @param client 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<Db2Schema, Db2Table, Db2View, Db2Function, Db2Procedure, Db2Sequence, Object> connectionIndex(ShellDb2Client client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellDb2Client client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
