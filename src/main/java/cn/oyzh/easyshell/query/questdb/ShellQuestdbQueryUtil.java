package cn.oyzh.easyshell.query.questdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.view.DBView;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * QuestDB 查询补全索引。
 * <p>
 * 补全索引用「连接对象 id」隔离，每个连接各自一份索引；索引按需创建，闲置一段时间后自动回收。
 * QuestDB 为单库时序数据库，无库/模式层级，作用域固定为 null。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellQuestdbQueryUtil {

    /**
     * 各连接的补全索引，键为连接对象 id
     */
    private static final ShellQueryIndexes<String, String, String, Object, Object, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    private ShellQuestdbQueryUtil() {
    }

    /**
     * 获取 Databases（QuestDB 无库层级，恒为空集）
     *
     * @param connectId 连接标识
     * @return 空集
     */
    public static Set<String> getDatabases(String connectId) {
        return Set.copyOf(INDEXES.index(connectId).databases());
    }

    /**
     * 获取 Tables
     *
     * @param connectId 连接标识
     * @return 表名称集合
     */
    public static Set<String> getTables(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).tables(null));
    }

    /**
     * 获取 Views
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
     * @param client QuestDB 客户端
     */
    public static void release(ShellQuestdbClient client) {
        if (client != null) {
            INDEXES.release(client.iid());
        }
    }

    /**
     * 首次补全时激活索引，已加载的作用域不重复拉取。
     *
     * @param client QuestDB 客户端
     */
    public static void activateIndex(ShellQuestdbClient client) {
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
     * @param client QuestDB 客户端
     */
    public static void updateIndex(ShellQuestdbClient client) {
        updateIndex(client, false);
    }

    /**
     * 后台更新对象索引。
     *
     * @param client   客户端
     * @param acquired 是否已通过 {@link ShellQueryIndex#tryBeginDatabasesLoad()} 占用加载任务
     */
    private static void updateIndex(ShellQuestdbClient client, boolean acquired) {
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
                for (DBTable table : client.<DBTable>selectTables(null, null)) {
                    tables.add(table.getName());
                }
                for (DBView view : client.<DBView>selectViews(null, null)) {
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
                logRefreshError("Update questdb query index failed", client, ex);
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
     * @param client QuestDB 客户端
     */
    public static void refreshIndex(ShellQuestdbClient client) {
        updateIndex(client);
    }

    /**
     * 刷新数据库索引。
     *
     * @param client QuestDB 客户端
     */
    public static void refreshDatabases(ShellQuestdbClient client) {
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
                logRefreshError("Refresh questdb database query index failed", client, ex);
            }
        });
    }

    /**
     * 失效其它作用域的索引
     *
     * @param client 客户端
     */
    public static void invalidateOtherScopes(ShellQuestdbClient client) {
        if (!isAvailable(client)) {
            return;
        }
        connectionIndex(client).invalidateOtherScopes();
    }

    /**
     * 刷新表索引。
     *
     * @param client QuestDB 客户端
     */
    public static void refreshTables(ShellQuestdbClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<String> tables = new ArrayList<>();
                for (DBTable table : client.<DBTable>selectTables(null, null)) {
                    tables.add(table.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.use(null).tables().clear();
                index.use(null).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh questdb table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client QuestDB 客户端
     */
    public static void refreshViews(ShellQuestdbClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<String> views = new ArrayList<>();
                for (DBView view : client.<DBView>selectViews(null, null)) {
                    views.add(view.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.use(null).views().clear();
                index.use(null).views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh questdb view query index failed", client, ex);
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
     * @param client QuestDB 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<String, String, String, Object, Object, Object, Object> connectionIndex(ShellQuestdbClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录刷新错误
     *
     * @param message 消息
     * @param client  客户端
     * @param ex      异常
     */
    private static void logRefreshError(String message, ShellQuestdbClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
