package cn.oyzh.easyshell.query.dameng;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.dameng.function.DamengFunction;
import cn.oyzh.easyshell.dameng.procedure.DamengProcedure;
import cn.oyzh.easyshell.dameng.schema.DamengSchema;
import cn.oyzh.easyshell.dameng.sequence.DamengSequence;
import cn.oyzh.easyshell.dameng.table.DamengTable;
import cn.oyzh.easyshell.dameng.view.DamengView;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;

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
    private static final ShellQueryIndex<DamengTable, DamengView, DamengFunction,
            DamengProcedure, DamengSequence, Object> INDEX = new ShellQueryIndex<>();

    /**
     * 模式列表
     */
    private static final List<DamengSchema> DB_SCHEMAS = new CopyOnWriteArrayList<>();

    /**
     * 获取模式列表
     *
     * @return 模式列表
     */
    public static List<DamengSchema> getSchemas() {
        return DB_SCHEMAS;
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<DamengTable> getTables() {
        return INDEX.tables();
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<DamengView> getViews() {
        return INDEX.views();
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<DamengFunction> getFunctions() {
        return INDEX.functions();
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<DamengProcedure> getProcedures() {
        return INDEX.procedures();
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public static List<DamengSequence> getSequences() {
        return INDEX.sequences();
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
        ShellQueryIndex.Scope<DamengTable, DamengView, DamengFunction,
                DamengProcedure, DamengSequence, Object> index = INDEX.use(schema);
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
    public static void refreshIndex(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String schema = INDEX.currentScope();
        ShellQueryIndex.Scope<DamengTable, DamengView, DamengFunction,
                DamengProcedure, DamengSequence, Object> index = INDEX.use(schema);
        ThreadUtil.start(() -> loadScope(client, schema, index));
    }

    /**
     * 刷新模式索引。
     *
     * @param client 客户端
     */
    public static void refreshSchemas(ShellDamengClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<DamengSchema> schemas = client.selectSchemas();
                if (!isAvailable(client)) {
                    return;
                }
                DB_SCHEMAS.clear();
                DB_SCHEMAS.addAll(schemas);
            } catch (Exception ex) {
                logRefreshError("Refresh dameng schema query index failed", client, ex);
            }
        });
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
                List<DamengTable> tables = client.selectTablesSimple(INDEX.currentScope(), null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.tables().clear();
                INDEX.tables().addAll(tables);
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
                List<DamengView> views = client.selectViewsSimple(INDEX.currentScope(), null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.views().clear();
                INDEX.views().addAll(views);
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
                List<DamengFunction> functions = client.selectFunctionsSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.functions().clear();
                INDEX.functions().addAll(functions);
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
                List<DamengProcedure> procedures = client.selectProceduresSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.procedures().clear();
                INDEX.procedures().addAll(procedures);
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
                List<DamengSequence> sequences = client.<DamengSequence>selectSequencesSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.sequences().clear();
                INDEX.sequences().addAll(sequences);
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
