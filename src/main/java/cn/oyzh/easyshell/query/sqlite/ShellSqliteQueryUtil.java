package cn.oyzh.easyshell.query.sqlite;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * SQLite 查询索引。
 * <p>
 * 补全索引用「连接对象id」隔离，每个连接各自一份索引，不同连接之间不会混用对象；
 * 索引按需创建，闲置一段时间后自动回收。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public final class ShellSqliteQueryUtil {

    /**
     * 各连接的补全索引，键为连接对象id
     */
    private static final ShellQueryIndexes<String, String, String, Object, Object, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    /**
     * 构造ShellSqliteQueryUtil实例
     */
    private ShellSqliteQueryUtil() {
    }

    /**
     * 获取Databases
     *
     * @param connectId 连接标识
     * @return 获取到的Databases
     */
    public static Set<String> getDatabases(String connectId) {
        return Set.copyOf(INDEXES.index(connectId).databases());
    }

    /**
     * 获取Tables
     *
     * @param connectId 连接标识
     * @return 获取到的Tables
     */
    public static Set<String> getTables(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).tables(null));
    }

    /**
     * 获取Views
     *
     * @param connectId 连接标识
     * @return 获取到的Views
     */
    public static Set<String> getViews(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).views(null));
    }

    /**
     * 释放指定连接的索引
     *
     * @param client SQLite客户端
     */
    public static void release(ShellSqliteClient client) {
        if (client != null) {
            INDEXES.release(client.iid());
        }
    }

    /**
     * 首次补全时激活索引，已加载的作用域不重复拉取。
     *
     * @param client SQLite客户端
     */
    public static void activateIndex(ShellSqliteClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
        if (index.isDatabasesLoaded() && index.scopeOf(null).isLoaded()) {
            return;
        }
        // CAS 占用：加载是异步的，加载窗口期内 isDatabasesLoaded/scope.isLoaded 均仍为 false，
        // 连续按键会重复触发 updateIndex 打满连接池；占用失败说明已有加载在途，直接返回
        if (index.tryBeginDatabasesLoad()) {
            updateIndex(client, true);
        }
    }

    /**
     * 后台更新对象索引。
     *
     * @param client SQLite客户端
     */
    public static void updateIndex(ShellSqliteClient client) {
        updateIndex(client, false);
    }

    /**
     * 后台更新对象索引。
     *
     * @param client   客户端
     * @param acquired 是否已通过 {@link ShellQueryIndex#tryBeginDatabasesLoad()} 占用加载任务
     */
    private static void updateIndex(ShellSqliteClient client, boolean acquired) {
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
                for (SQLiteTable table : client.<SQLiteTable>selectTables(null, null)) {
                    tables.add(table.getName());
                }
                for (SQLiteView view : client.<SQLiteView>selectViews(null, null)) {
                    views.add(view.getName());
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
                logRefreshError("Update sqlite query index failed", client, ex);
            } finally {
                if (acquired) {
                    connectionIndex(client).endDatabasesLoad();
                }
            }
        });
    }

    /**
     * 刷新对象索引。
     *
     * @param client SQLite客户端
     */
    public static void refreshIndex(ShellSqliteClient client) {
        updateIndex(client);
    }

    /**
     * 刷新数据库索引。
     *
     * @param client SQLite客户端
     */
    public static void refreshDatabases(ShellSqliteClient client) {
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
                logRefreshError("Refresh sqlite database query index failed", client, ex);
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
    public static void invalidateOtherScopes(ShellSqliteClient client) {
        if (!isAvailable(client)) {
            return;
        }
        connectionIndex(client).invalidateOtherScopes();
    }

    /**
     * 刷新表索引。
     *
     * @param client SQLite客户端
     */
    public static void refreshTables(ShellSqliteClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<String> tables = new ArrayList<>();
                for (SQLiteTable table : client.<SQLiteTable>selectTables(null, null)) {
                    tables.add(table.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.use(null).tables().clear();
                index.use(null).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh sqlite table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client SQLite客户端
     */
    public static void refreshViews(ShellSqliteClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<String> views = new ArrayList<>();
                for (SQLiteView view : client.<SQLiteView>selectViews(null, null)) {
                    views.add(view.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.use(null).views().clear();
                index.use(null).views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh sqlite view query index failed", client, ex);
            }
        });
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

    /**
     * 获取连接索引
     *
     * @param client SQLite客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<String, String, String, Object, Object, Object, Object> connectionIndex(ShellSqliteClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellSqliteClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
