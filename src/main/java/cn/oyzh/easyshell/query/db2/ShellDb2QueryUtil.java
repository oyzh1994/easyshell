package cn.oyzh.easyshell.query.db2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.function.Db2Function;
import cn.oyzh.easyshell.db2.procedure.Db2Procedure;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.db2.sequence.Db2Sequence;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.view.Db2View;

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
    private static final ShellQueryIndex<Db2Table, Db2View, Db2Function,
            Db2Procedure, Db2Sequence, Object> INDEX = new ShellQueryIndex<>();

    /**
     * 模式列表
     */
    private static final List<Db2Schema> DB_SCHEMAS = new CopyOnWriteArrayList<>();

    /**
     * 获取模式列表
     *
     * @return 模式列表
     */
    public static List<Db2Schema> getSchemas() {
        return DB_SCHEMAS;
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<Db2Table> getTables() {
        return INDEX.tables();
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<Db2View> getViews() {
        return INDEX.views();
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<Db2Function> getFunctions() {
        return INDEX.functions();
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<Db2Procedure> getProcedures() {
        return INDEX.procedures();
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public static List<Db2Sequence> getSequences() {
        return INDEX.sequences();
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
        ShellQueryIndex.Scope<Db2Table, Db2View, Db2Function,
                Db2Procedure, Db2Sequence, Object> index = INDEX.use(schema);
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
    public static void refreshIndex(ShellDb2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        String schema = INDEX.currentScope();
        ShellQueryIndex.Scope<Db2Table, Db2View, Db2Function,
                Db2Procedure, Db2Sequence, Object> index = INDEX.use(schema);
        ThreadUtil.start(() -> loadScope(client, schema, index));
    }

    /**
     * 刷新模式索引。
     *
     * @param client 客户端
     */
    public static void refreshSchemas(ShellDb2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<Db2Schema> schemas = client.selectSchemas();
                if (!isAvailable(client)) {
                    return;
                }
                DB_SCHEMAS.clear();
                DB_SCHEMAS.addAll(schemas);
            } catch (Exception ex) {
                logRefreshError("Refresh db2 schema query index failed", client, ex);
            }
        });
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
                List<Db2Table> tables = client.selectTablesSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.tables().clear();
                INDEX.tables().addAll(tables);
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
                List<Db2View> views = client.selectViewsSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.views().clear();
                INDEX.views().addAll(views);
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
                List<Db2Function> functions = client.selectFunctionsSimple(INDEX.currentScope(), INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.functions().clear();
                INDEX.functions().addAll(functions);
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
                List<Db2Procedure> procedures = client.selectProceduresSimple(null, INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.procedures().clear();
                INDEX.procedures().addAll(procedures);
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
                List<Db2Sequence> sequences = client.<Db2Sequence>selectSequencesSimple(INDEX.currentScope(), INDEX.currentScope());
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.sequences().clear();
                INDEX.sequences().addAll(sequences);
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
