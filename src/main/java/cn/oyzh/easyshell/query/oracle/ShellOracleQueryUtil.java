package cn.oyzh.easyshell.query.oracle;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.oracle.function.OracleFunction;
import cn.oyzh.easyshell.oracle.procedure.OracleProcedure;
import cn.oyzh.easyshell.oracle.schema.OracleSchema;
import cn.oyzh.easyshell.oracle.sequence.OracleSequence;
import cn.oyzh.easyshell.oracle.table.OracleTable;
import cn.oyzh.easyshell.oracle.view.OracleView;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Oracle查询工具类
 * <p>
 * 补全索引以当前模式为采集范围：仅加载当前模式下的对象，不再加载其他模式的数据。
 * 两层结构下展示模式列表，不展示库列表。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOracleQueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellOracleQueryUtil() {
    }

    /**
     * 补全索引
     */
    private static final ShellQueryIndex<OracleTable, OracleView, OracleFunction,
            OracleProcedure, OracleSequence, Object> INDEX = new ShellQueryIndex<>();

    /**
     * 模式列表
     */
    private static final List<OracleSchema> DB_SCHEMAS = new CopyOnWriteArrayList<>();

    /**
     * 获取模式列表
     *
     * @return 模式列表
     */
    public static List<OracleSchema> getSchemas() {
        return DB_SCHEMAS;
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<OracleTable> getTables() {
        return INDEX.tables();
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<OracleView> getViews() {
        return INDEX.views();
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<OracleFunction> getFunctions() {
        return INDEX.functions();
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<OracleProcedure> getProcedures() {
        return INDEX.procedures();
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public static List<OracleSequence> getSequences() {
        return INDEX.sequences();
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<OracleColumn> getColumns() {
        return List.of();
    }

    /**
     * 更新索引
     * <p>
     * Oracle的库由连接固定，模式由查询页确定，因此连接建立时仅刷新模式列表。
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellOracleClient client) {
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
    public static void useScope(ShellOracleClient client, String schema) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex.Scope<OracleTable, OracleView, OracleFunction,
                OracleProcedure, OracleSequence, Object> index = INDEX.use(schema);
        if (index.isLoaded()) {
            return;
        }
        ThreadUtil.start(() -> loadScope(client, schema, index));
    }

    /**
     * 刷新查询索引。
     *
     * @param client 客户端
     */
    public static void refreshIndex(ShellOracleClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String schema = INDEX.currentScope();
        ShellQueryIndex.Scope<OracleTable, OracleView, OracleFunction,
                OracleProcedure, OracleSequence, Object> index = INDEX.use(schema);
        ThreadUtil.start(() -> loadScope(client, schema, index));
    }

    /**
     * 刷新模式索引。
     *
     * @param client 客户端
     */
    public static void refreshSchemas(ShellOracleClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<OracleSchema> schemas = client.selectSchemas();
                if (!isAvailable(client)) {
                    return;
                }
                DB_SCHEMAS.clear();
                DB_SCHEMAS.addAll(schemas);
            } catch (Exception ex) {
                logRefreshError("Refresh oracle schema query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新表索引。
     *
     * @param client 客户端
     */
    public static void refreshTables(ShellOracleClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<OracleTable> tables = client.selectTablesSimple(INDEX.currentScope(), null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.tables().clear();
                INDEX.tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh oracle table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellOracleClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<OracleView> views = client.selectViewsSimple(INDEX.currentScope(), null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.views().clear();
                INDEX.views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh oracle view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellOracleClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<OracleFunction> functions = client.selectFunctionsSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.functions().clear();
                INDEX.functions().addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh oracle function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellOracleClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<OracleProcedure> procedures = client.selectProceduresSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.procedures().clear();
                INDEX.procedures().addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh oracle procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新序列索引。
     *
     * @param client 客户端
     */
    public static void refreshSequences(ShellOracleClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<OracleSequence> sequences = client.selectSequencesSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.sequences().clear();
                INDEX.sequences().addAll(sequences);
            } catch (Exception ex) {
                logRefreshError("Refresh oracle sequence query index failed", client, ex);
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
    private static void loadScope(ShellOracleClient client, String schema,
                                  ShellQueryIndex.Scope<OracleTable, OracleView, OracleFunction,
                                          OracleProcedure, OracleSequence, Object> index) {
        try {
            List<OracleTable> tables = client.selectTablesSimple(null, schema);
            List<OracleView> views = client.selectViewsSimple(null, schema);
            List<OracleFunction> functions = client.selectFunctionsSimple(null, schema);
            List<OracleProcedure> procedures = client.selectProceduresSimple(null, schema);
            List<OracleSequence> sequences = client.selectSequencesSimple(null, schema);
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
            logRefreshError("Update oracle query index failed", client, ex);
        }
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellOracleClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
