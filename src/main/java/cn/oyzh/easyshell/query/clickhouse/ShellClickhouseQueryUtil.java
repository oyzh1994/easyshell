package cn.oyzh.easyshell.query.clickhouse;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseTable;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.query.ShellQueryEditor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * ClickHouse 查询补全索引。
 * <p>
 * 以数据库为作用域缓存库/表/视图候选，按连接隔离；仅用于编辑器补全，不参与业务查询。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public final class ShellClickhouseQueryUtil {

    private static final ShellQueryIndexes<String, String, String, Object, Object, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    private ShellClickhouseQueryUtil() {
    }

    public static Set<String> getDatabases(String connectId) {
        return Set.copyOf(INDEXES.index(connectId).databases());
    }

    public static Set<String> getTables(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).tables(null));
    }

    public static Set<String> getViews(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).views(null));
    }

    public static void release(ShellClickhouseClient client) {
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
    public static void useScope(ShellClickhouseClient client, String database) {
        activateIndex(client);
    }

    public static void activateIndex(ShellClickhouseClient client) {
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

    public static void bindCompletion(ShellQueryEditor editor, ShellClickhouseClient client) {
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

    public static void updateIndex(ShellClickhouseClient client) {
        updateIndex(client, false);
    }

    private static void updateIndex(ShellClickhouseClient client, boolean acquired) {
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
                List<String> views = new ArrayList<>();
                for (String database : databases) {
                    if ("system".equalsIgnoreCase(database) || "information_schema".equalsIgnoreCase(database)) {
                        continue;
                    }
                    List<ClickhouseTable> tableList = client.selectTables(client.tableParam(database, null, null, false));
                    for (ClickhouseTable table : tableList) {
                        tables.add(table.getName());
                    }
                    List<ClickhouseView> viewList = client.selectViews(client.viewParam(database, null, null));
                    for (ClickhouseView view : viewList) {
                        views.add(view.getName());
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
                index.views().addAll(views);
                index.use(null).setLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Update ClickHouse query index failed", client, ex);
            } finally {
                if (acquired) {
                    connectionIndex(client).endDatabasesLoad();
                }
            }
        });
    }

    public static void refreshIndex(ShellClickhouseClient client) {
        updateIndex(client);
    }

    public static void refreshDatabases(ShellClickhouseClient client) {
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
                logRefreshError("Refresh ClickHouse database query index failed", client, ex);
            }
        });
    }

    public static void invalidateOtherScopes(ShellClickhouseClient client) {
        if (isAvailable(client)) {
            connectionIndex(client).invalidateOtherScopes();
        }
    }

    public static void refreshTables(ShellClickhouseClient client) {
        refreshIndex(client);
    }

    public static void refreshViews(ShellClickhouseClient client) {
        refreshIndex(client);
    }

    public static ShellQueryIndex<String, String, String, Object, Object, Object, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    private static ShellQueryIndex<String, String, String, Object, Object, Object, Object> connectionIndex(ShellClickhouseClient client) {
        return INDEXES.index(client.iid());
    }

    private static void logRefreshError(String message, ShellClickhouseClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}