package cn.oyzh.easyshell.query.tdengine;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.query.ShellQueryEditor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * TDengine 查询补全索引。
 * <p>
 * 以数据库为作用域缓存库/表/超级表候选，按连接隔离；仅用于编辑器补全，不参与业务查询。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellTdengineQueryUtil {

    private static final ShellQueryIndexes<String, String, String, Object, Object, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    private ShellTdengineQueryUtil() {
    }

    public static Set<String> getDatabases(String connectId) {
        return Set.copyOf(INDEXES.index(connectId).databases());
    }

    public static Set<String> getTables(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).tables(null));
    }

    public static void release(ShellTdengineClient client) {
        if (client != null) {
            INDEXES.release(client.iid());
        }
    }

    /**
     * 切换补全作用域并加载索引
     *
     * @param client   客户端
     * @param database 数据库名称
     */
    public static void useScope(ShellTdengineClient client, String database) {
        activateIndex(client);
    }

    public static void activateIndex(ShellTdengineClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
        if (index.isDatabasesLoaded() && index.scopeOf(null).isLoaded()) {
            return;
        }
        if (index.tryBeginDatabasesLoad()) {
            updateIndex(client, true);
        }
    }

    public static void bindCompletion(ShellQueryEditor editor, ShellTdengineClient client) {
        if (editor == null || !isAvailable(client)) {
            return;
        }
        editor.bindCompletion(client.iid(), null,
                () -> activateIndex(client),
                () -> {
                    ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = index(client.iid());
                    return index.isDatabasesLoaded() && index.scopeOf(null).isLoaded();
                });
    }

    public static void updateIndex(ShellTdengineClient client) {
        updateIndex(client, false);
    }

    private static void updateIndex(ShellTdengineClient client, boolean acquired) {
        if (!isAvailable(client)) {
            if (acquired) {
                connectionIndex(client).endDatabasesLoad();
            }
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<String> databases = new ArrayList<>(client.databaseNames());
                List<String> tables = new ArrayList<>();
                for (String database : databases) {
                    if ("information_schema".equalsIgnoreCase(database)
                            || "performance_schema".equalsIgnoreCase(database)
                            || "log".equalsIgnoreCase(database)) {
                        continue;
                    }
                    List<TdengineTable> tableList = client.selectTables(client.tableParam(database, null, null, false));
                    for (TdengineTable table : tableList) {
                        tables.add(table.getName());
                    }
                    DBTableSelectParam stableParam = new DBTableSelectParam(database, null);
                    List<TdengineTable> stableList = client.selectStables(stableParam);
                    for (TdengineTable stable : stableList) {
                        tables.add(stable.getName());
                    }
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.databases().clear();
                index.databases().addAll(databases);
                index.setDatabasesLoaded(true);
                index.use(null).clear();
                index.tables().addAll(tables);
                index.use(null).setLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Update TDengine query index failed", client, ex);
            } finally {
                if (acquired) {
                    connectionIndex(client).endDatabasesLoad();
                }
            }
        });
    }

    public static void refreshIndex(ShellTdengineClient client) {
        updateIndex(client);
    }

    public static void refreshDatabases(ShellTdengineClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<String> databases = new ArrayList<>(client.databaseNames());
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.databases().clear();
                index.databases().addAll(databases);
                index.setDatabasesLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Refresh TDengine database query index failed", client, ex);
            }
        });
    }

    public static void invalidateOtherScopes(ShellTdengineClient client) {
        if (isAvailable(client)) {
            connectionIndex(client).invalidateOtherScopes();
        }
    }

    public static void refreshTables(ShellTdengineClient client) {
        refreshIndex(client);
    }

    public static ShellQueryIndex<String, String, String, Object, Object, Object, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    private static ShellQueryIndex<String, String, String, Object, Object, Object, Object> connectionIndex(ShellTdengineClient client) {
        return INDEXES.index(client.iid());
    }

    private static void logRefreshError(String message, ShellTdengineClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
