package cn.oyzh.easyshell.query.iris;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisFunction;
import cn.oyzh.easyshell.iris.object.IrisProcedure;
import cn.oyzh.easyshell.iris.object.IrisSchema;
import cn.oyzh.easyshell.iris.object.IrisSequence;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.easyshell.iris.object.IrisView;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * InterSystems IRIS查询补全索引工具
 * <p>
 * 以「命名空间.模式」为作用域采集当前作用域下的表/视图/函数/过程，序列恒空（IRIS 无 SQL SEQUENCE）。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisQueryUtil {

    private static final ShellQueryIndexes<IrisSchema, IrisTable, IrisView, IrisFunction, IrisProcedure, IrisSequence, Object> INDEXES = new ShellQueryIndexes<>();

    private static final List<IrisColumn> DB_COLUMNS = new CopyOnWriteArrayList<>();

    private ShellIrisQueryUtil() {
    }

    public static List<IrisSchema> getSchemas(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    public static List<IrisTable> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    public static List<IrisView> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    public static List<IrisFunction> getFunctions(String connectId, String scope) {
        return INDEXES.index(connectId).functions(scope);
    }

    public static List<IrisProcedure> getProcedures(String connectId, String scope) {
        return INDEXES.index(connectId).procedures(scope);
    }

    public static List<IrisSequence> getSequences(String connectId, String scope) {
        return List.of();
    }

    public static List<IrisColumn> getColumns() {
        return DB_COLUMNS;
    }

    public static void updateIndex(ShellIrisClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String scope = new IrisDataAdapter().defaultScope(client);
        useScope(client, scope);
    }

    public static void useScope(ShellIrisClient client, String scope) {
        if (!isAvailable(client)) {
            return;
        }
        String effectiveScope = StringUtil.isBlank(scope) ? new IrisDataAdapter().defaultScope(client) : scope;
        ShellQueryIndex<IrisSchema, IrisTable, IrisView, IrisFunction, IrisProcedure, IrisSequence, Object> connIndex = connectionIndex(client);
        ShellQueryIndex.Scope<IrisTable, IrisView, IrisFunction, IrisProcedure, IrisSequence, Object> index = connIndex.use(effectiveScope);
        if (!index.tryBeginLoad()) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                loadScope(client, effectiveScope, index);
            } finally {
                index.endLoad();
            }
        });
    }

    public static void refreshIndex(ShellIrisClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String scope = connectionIndex(client).currentScope();
        ShellQueryIndex.Scope<IrisTable, IrisView, IrisFunction, IrisProcedure, IrisSequence, Object> index = connectionIndex(client).use(scope);
        ThreadUtil.start(() -> loadScope(client, scope, index));
        invalidateOtherScopes(client);
    }

    public static void refreshSchemas(ShellIrisClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = IrisDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                List<IrisSchema> schemas = client.selectSchemas(database);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).databases().clear();
                connectionIndex(client).databases().addAll(schemas);
                connectionIndex(client).setDatabasesLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Refresh IRIS schema query index failed", client, ex);
            }
        });
    }

    public static void invalidateOtherScopes(ShellIrisClient client) {
        if (!isAvailable(client)) {
            return;
        }
        connectionIndex(client).invalidateOtherScopes();
    }

    public static void refreshTables(ShellIrisClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = IrisDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(connectionIndex(client).currentScope());
                List<IrisTable> tables = client.selectTablesSimple(database, schema);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).tables().clear();
                connectionIndex(client).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh IRIS table query index failed", client, ex);
            }
        });
    }

    public static void refreshViews(ShellIrisClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = IrisDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(connectionIndex(client).currentScope());
                List<IrisView> views = client.selectViewsSimple(database, schema);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).views().clear();
                connectionIndex(client).views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh IRIS view query index failed", client, ex);
            }
        });
    }

    public static void refreshFunctions(ShellIrisClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = IrisDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(connectionIndex(client).currentScope());
                List<IrisFunction> functions = client.selectFunctionsSimple(database, schema);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).functions().clear();
                connectionIndex(client).functions().addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh IRIS function query index failed", client, ex);
            }
        });
    }

    public static void refreshProcedures(ShellIrisClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = IrisDataAdapter.scopeDatabase(connectionIndex(client).currentScope());
                String schema = scopeSchema(connectionIndex(client).currentScope());
                List<IrisProcedure> procedures = client.selectProceduresSimple(database, schema);
                if (!isAvailable(client)) {
                    return;
                }
                connectionIndex(client).procedures().clear();
                connectionIndex(client).procedures().addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh IRIS procedure query index failed", client, ex);
            }
        });
    }

    public static void refreshSequences(ShellIrisClient client) {
        if (client != null) {
            connectionIndex(client).sequences().clear();
        }
    }

    private static void loadScope(ShellIrisClient client, String scope,
                                  ShellQueryIndex.Scope<IrisTable, IrisView, IrisFunction, IrisProcedure, IrisSequence, Object> index) {
        try {
            String database = IrisDataAdapter.scopeDatabase(scope);
            String schema = scopeSchema(scope);
            List<IrisTable> tables = client.selectTablesSimple(database, schema);
            List<IrisView> views = client.selectViewsSimple(database, schema);
            List<IrisFunction> functions = client.selectFunctionsSimple(database, schema);
            List<IrisProcedure> procedures = client.selectProceduresSimple(database, schema);
            List<IrisSchema> schemas = client.selectSchemas(database);
            if (!isAvailable(client)) {
                return;
            }
            index.clear();
            index.tables().addAll(tables);
            index.views().addAll(views);
            index.functions().addAll(functions);
            index.procedures().addAll(procedures);
            index.sequences().clear();
            index.setLoaded(true);
            connectionIndex(client).databases().clear();
            connectionIndex(client).databases().addAll(schemas);
            connectionIndex(client).setDatabasesLoaded(true);
        } catch (Exception ex) {
            logRefreshError("Update IRIS query index failed", client, ex);
        }
    }

    private static String scopeSchema(String scope) {
        String schema = IrisDataAdapter.scopeSchema(scope);
        return StringUtil.isNotBlank(schema) ? schema : "SQLUser";
    }

    public static ShellQueryIndex<IrisSchema, IrisTable, IrisView, IrisFunction, IrisProcedure, IrisSequence, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    private static ShellQueryIndex<IrisSchema, IrisTable, IrisView, IrisFunction, IrisProcedure, IrisSequence, Object> connectionIndex(ShellIrisClient client) {
        return INDEXES.index(client.iid());
    }

    private static void logRefreshError(String message, ShellIrisClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
