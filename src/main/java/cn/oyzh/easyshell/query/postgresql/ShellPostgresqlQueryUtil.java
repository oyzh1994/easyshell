package cn.oyzh.easyshell.query.postgresql;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.function.PostgresqlFunction;
import cn.oyzh.easyshell.postgresql.procedure.PostgresqlProcedure;
import cn.oyzh.easyshell.postgresql.schema.PostgresqlSchema;
import cn.oyzh.easyshell.postgresql.sequence.PostgresqlSequence;
import cn.oyzh.easyshell.postgresql.table.PostgresqlTable;
import cn.oyzh.easyshell.postgresql.view.PostgresqlView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * PostgreSQL查询工具类
 * <p>
 * 补全索引以连接的默认库为采集范围：编辑器里的 SQL 默认就在该库执行，
 * 若跨库采集会把当前库不存在的对象也提示出来。库与模式分层的展示由树节点负责，
 * 需要指定库的补全可在后续按 (库, 模式) 缓存。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPostgresqlQueryUtil {

    /**
     * 模式（PostgreSQL中dbName实际为schema）
     */
    private static final List<PostgresqlSchema> DB_SCHEMAS = new CopyOnWriteArrayList<>();

    /**
     * 表
     */
    private static final List<PostgresqlTable> DB_TABLES = new CopyOnWriteArrayList<>();

    /**
     * 视图
     */
    private static final List<PostgresqlView> DB_VIEWS = new CopyOnWriteArrayList<>();

    /**
     * 函数
     */
    private static final List<PostgresqlFunction> DB_FUNCTIONS = new CopyOnWriteArrayList<>();

    /**
     * 过程
     */
    private static final List<PostgresqlProcedure> DB_PROCEDURES = new CopyOnWriteArrayList<>();

    /**
     * 序列
     */
    private static final List<PostgresqlSequence> DB_SEQUENCES = new CopyOnWriteArrayList<>();

    /**
     * 字段
     */
    private static final List<PostgresqlColumn> DB_COLUMNS = new CopyOnWriteArrayList<>();

    /**
     * 获取模式列表
     *
     * @return 模式列表
     */
    public static List<PostgresqlSchema> getSchemas() {
        return DB_SCHEMAS;
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<PostgresqlTable> getTables() {
        return DB_TABLES;
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<PostgresqlView> getViews() {
        return DB_VIEWS;
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<PostgresqlFunction> getFunctions() {
        return DB_FUNCTIONS;
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<PostgresqlProcedure> getProcedures() {
        return DB_PROCEDURES;
    }

    /**
     * 获取序列列表
     *
     * @return 序列列表
     */
    public static List<PostgresqlSequence> getSequences() {
        return DB_SEQUENCES;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<PostgresqlColumn> getColumns() {
        return DB_COLUMNS;
    }

    /**
     * 是否系统模式
     * <p>
     * PostgreSQL的系统信息保存在pg_catalog、information_schema等模式中，
     * 这些模式下的对象不参与提示。
     *
     * @param schema 模式名称
     * @return 结果
     */
    private static boolean isSystemSchema(String schema) {
        if (schema == null) {
            return true;
        }
        return StringUtil.equalsAnyIgnoreCase(schema, "pg_catalog", "information_schema", "pg_toast")
                || StringUtil.startWithIgnoreCase(schema, "pg_temp_")
                || StringUtil.startWithIgnoreCase(schema, "pg_toast_temp_");
    }

    /**
     * 更新索引
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellPostgresqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> refreshAll(client));
    }

    /**
     * 刷新查询索引。
     *
     * @param client 客户端
     */
    public static void refreshIndex(ShellPostgresqlClient client) {
        updateIndex(client);
    }

    /**
     * 刷新模式索引。
     *
     * @param client 客户端
     */
    public static void refreshSchemas(ShellPostgresqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<PostgresqlSchema> schemas = client.selectSchemas();
                if (!isAvailable(client)) {
                    return;
                }
                DB_SCHEMAS.clear();
                DB_SCHEMAS.addAll(schemas);
            } catch (Exception ex) {
                logRefreshError("Refresh postgresql schema query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新表索引。
     *
     * @param client 客户端
     */
    public static void refreshTables(ShellPostgresqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<PostgresqlSchema> schemas = client.selectSchemas();
                List<PostgresqlTable> tables = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (PostgresqlSchema schema : schemas) {
                    if (!isSystemSchema(schema.getName())) {
                        tasks.add(() -> tables.addAll(client.selectTablesSimple(schema.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_TABLES.clear();
                DB_TABLES.addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh postgresql table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellPostgresqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<PostgresqlSchema> schemas = client.selectSchemas();
                List<PostgresqlView> views = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (PostgresqlSchema schema : schemas) {
                    if (!isSystemSchema(schema.getName())) {
                        tasks.add(() -> views.addAll(client.selectViewsSimple(schema.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_VIEWS.clear();
                DB_VIEWS.addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh postgresql view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellPostgresqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<PostgresqlSchema> schemas = client.selectSchemas();
                List<PostgresqlFunction> functions = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (PostgresqlSchema schema : schemas) {
                    if (!isSystemSchema(schema.getName())) {
                        tasks.add(() -> functions.addAll(client.selectFunctionsSimple(schema.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_FUNCTIONS.clear();
                DB_FUNCTIONS.addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh postgresql function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellPostgresqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<PostgresqlSchema> schemas = client.selectSchemas();
                List<PostgresqlProcedure> procedures = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (PostgresqlSchema schema : schemas) {
                    if (!isSystemSchema(schema.getName())) {
                        tasks.add(() -> procedures.addAll(client.selectProceduresSimple(schema.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_PROCEDURES.clear();
                DB_PROCEDURES.addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh postgresql procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新序列索引。
     *
     * @param client 客户端
     */
    public static void refreshSequences(ShellPostgresqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<PostgresqlSchema> schemas = client.selectSchemas();
                List<PostgresqlSequence> sequences = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (PostgresqlSchema schema : schemas) {
                    if (!isSystemSchema(schema.getName())) {
                        tasks.add(() -> {
                            try {
                                sequences.addAll(client.selectSequencesSimple(schema.getName()));
                            } catch (Exception ex) {
                                if (isAvailable(client)) {
                                    JulLog.warn("Load postgresql sequence query index failed, schema: " + schema.getName(), ex);
                                }
                            }
                        });
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_SEQUENCES.clear();
                DB_SEQUENCES.addAll(sequences);
            } catch (Exception ex) {
                logRefreshError("Refresh postgresql sequence query index failed", client, ex);
            }
        });
    }

    private static void refreshAll(ShellPostgresqlClient client) {
        try {
            List<PostgresqlSchema> schemas = client.selectSchemas();
            List<PostgresqlTable> tables = new CopyOnWriteArrayList<>();
            List<PostgresqlView> views = new CopyOnWriteArrayList<>();
            List<PostgresqlFunction> functions = new CopyOnWriteArrayList<>();
            List<PostgresqlProcedure> procedures = new CopyOnWriteArrayList<>();
            List<PostgresqlSequence> sequences = new CopyOnWriteArrayList<>();
            List<Runnable> tasks = new ArrayList<>();
            for (PostgresqlSchema schema : schemas) {
                if (!isSystemSchema(schema.getName())) {
                    tasks.add(() -> tables.addAll(client.selectTablesSimple(schema.getName())));
                    tasks.add(() -> views.addAll(client.selectViewsSimple(schema.getName())));
                    tasks.add(() -> functions.addAll(client.selectFunctionsSimple(schema.getName())));
                    tasks.add(() -> procedures.addAll(client.selectProceduresSimple(schema.getName())));
                    tasks.add(() -> {
                        try {
                            sequences.addAll(client.selectSequencesSimple(schema.getName()));
                        } catch (Exception ex) {
                            if (isAvailable(client)) {
                                JulLog.warn("Load postgresql sequence query index failed, schema: " + schema.getName(), ex);
                            }
                        }
                    });
                }
            }
            ThreadUtil.submit(tasks);
            if (!isAvailable(client)) {
                return;
            }
            DB_SCHEMAS.clear();
            DB_SCHEMAS.addAll(schemas);
            DB_TABLES.clear();
            DB_TABLES.addAll(tables);
            DB_VIEWS.clear();
            DB_VIEWS.addAll(views);
            DB_FUNCTIONS.clear();
            DB_FUNCTIONS.addAll(functions);
            DB_PROCEDURES.clear();
            DB_PROCEDURES.addAll(procedures);
            DB_SEQUENCES.clear();
            DB_SEQUENCES.addAll(sequences);
        } catch (Exception ex) {
            logRefreshError("Update postgresql query index failed", client, ex);
        }
    }

    private static void logRefreshError(String message, ShellPostgresqlClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
