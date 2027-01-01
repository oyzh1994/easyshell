package cn.oyzh.easyshell.query.hive;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Hive 查询补全索引。
 * <p>
 * 以数据库为作用域缓存库/表/视图候选，按连接隔离；仅用于编辑器补全，不参与业务查询。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellHiveQueryUtil {

    /**
     * 各连接的补全索引，键为连接对象 id
     */
    private static final ShellQueryIndexes<String, String, String, Object, Object, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    private ShellHiveQueryUtil() {
    }

    /**
     * 获取数据库名称集合
     *
     * @param connectId 连接标识
     * @return 数据库名称集合
     */
    public static Set<String> getDatabases(String connectId) {
        return Set.copyOf(INDEXES.index(connectId).databases());
    }

    /**
     * 获取表名称集合
     *
     * @param connectId 连接标识
     * @return 表名称集合
     */
    public static Set<String> getTables(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).tables(null));
    }

    /**
     * 获取视图名称集合
     *
     * @param connectId 连接标识
     * @return 视图名称集合
     */
    public static Set<String> getViews(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).views(null));
    }

    /**
     * 释放指定连接的索引
     *
     * @param client Hive 客户端
     */
    public static void release(ShellHiveClient client) {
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
    public static void useScope(ShellHiveClient client, String database) {
        activateIndex(client);
    }

    /**
     * 首次补全时激活索引，已加载的作用域不重复拉取
     *
     * @param client Hive 客户端
     */
    public static void activateIndex(ShellHiveClient client) {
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

    /**
     * 绑定编辑器补全
     *
     * @param editor 编辑器
     * @param client 客户端
     */
    public static void bindCompletion(ShellQueryEditor editor, ShellHiveClient client) {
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

    /**
     * 后台更新对象索引
     *
     * @param client Hive 客户端
     */
    public static void updateIndex(ShellHiveClient client) {
        updateIndex(client, false);
    }

    private static void updateIndex(ShellHiveClient client, boolean acquired) {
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
                    if (ShellHiveHelper.isSystemDatabase(database)) {
                        continue;
                    }
                    for (DBTable table : client.<DBTable>selectTables(new DBTableSelectParam(database, null))) {
                        tables.add(table.getName());
                    }
                    for (DBView view : client.<DBView>selectViews(new DBViewSelectParam(database, null, null))) {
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
                logRefreshError("Update Hive query index failed", client, ex);
            } finally {
                if (acquired) {
                    connectionIndex(client).endDatabasesLoad();
                }
            }
        });
    }

    /**
     * 刷新对象索引
     *
     * @param client Hive 客户端
     */
    public static void refreshIndex(ShellHiveClient client) {
        updateIndex(client);
    }

    /**
     * 刷新数据库索引
     *
     * @param client Hive 客户端
     */
    public static void refreshDatabases(ShellHiveClient client) {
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
                logRefreshError("Refresh Hive database query index failed", client, ex);
            }
        });
    }

    /**
     * 失效其它作用域的索引
     *
     * @param client 客户端
     */
    public static void invalidateOtherScopes(ShellHiveClient client) {
        if (isAvailable(client)) {
            connectionIndex(client).invalidateOtherScopes();
        }
    }

    /**
     * 刷新表索引
     *
     * @param client Hive 客户端
     */
    public static void refreshTables(ShellHiveClient client) {
        refreshIndex(client);
    }

    /**
     * 刷新视图索引
     *
     * @param client Hive 客户端
     */
    public static void refreshViews(ShellHiveClient client) {
        refreshIndex(client);
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<String, String, String, Object, Object, Object, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    private static ShellQueryIndex<String, String, String, Object, Object, Object, Object> connectionIndex(ShellHiveClient client) {
        return INDEXES.index(client.iid());
    }

    private static void logRefreshError(String message, ShellHiveClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
