package cn.oyzh.easyshell.query.influxdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.table.DBTable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * InfluxDB 查询补全索引。
 * <p>
 * 补全索引用「连接对象 id」隔离，每个连接各自一份索引；索引按数据库作用域维护 measurement 列表。
 * InfluxDB 语法为 InfluxQL（time 为必填时间边界、测量名双引号、标签/字段值为单引号字符串）。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellInfluxdbQueryUtil {

    /**
     * 各连接的补全索引，键为连接对象 id
     */
    private static final ShellQueryIndexes<String, String, String, Object, Object, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    private ShellInfluxdbQueryUtil() {
    }

    /**
     * 获取 Databases
     *
     * @param connectId 连接标识
     * @return 数据库名称集合
     */
    public static Set<String> getDatabases(String connectId) {
        return new LinkedHashSet<>(INDEXES.index(connectId).databases());
    }

    /**
     * 获取 Tables（当前数据库作用域）
     *
     * @param connectId 连接标识
     * @return 表名称集合
     */
    public static Set<String> getTables(String connectId) {
        ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = INDEXES.index(connectId);
        return new LinkedHashSet<>(index.tables(index.currentScope()));
    }

    /**
     * 获取 Views（InfluxDB 不支持视图，恒为空集）
     *
     * @param connectId 连接标识
     * @return 空集
     */
    public static Set<String> getViews(String connectId) {
        return Set.of();
    }

    /**
     * 释放指定连接的索引
     *
     * @param client InfluxDB 客户端
     */
    public static void release(ShellInfluxdbClient client) {
        if (client != null) {
            INDEXES.release(client.iid());
        }
    }

    /**
     * 首次补全时激活索引，已加载的作用域不重复拉取。
     *
     * @param client InfluxDB 客户端
     */
    public static void activateIndex(ShellInfluxdbClient client) {
        activateIndex(client, client == null ? null : client.currentDatabase());
    }

    /**
     * 首次补全时激活指定数据库作用域的索引。
     *
     * @param client     InfluxDB 客户端
     * @param database   数据库名称
     */
    public static void activateIndex(ShellInfluxdbClient client, String database) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
        index.use(database);
        if (index.isDatabasesLoaded() && index.scopeOf(database).isLoaded()) {
            return;
        }
        // CAS 占用：加载是异步的，加载窗口期内 isDatabasesLoaded/scope.isLoaded 均仍为 false，
        // 连续按键会重复触发 updateIndex 打满连接池；占用失败说明已有加载在途，直接返回
        if (index.tryBeginDatabasesLoad()) {
            updateIndex(client, database, true);
        }
    }

    /**
     * 后台更新对象索引。
     *
     * @param client InfluxDB 客户端
     */
    public static void updateIndex(ShellInfluxdbClient client) {
        updateIndex(client, client == null ? null : client.currentDatabase(), false);
    }

    /**
     * 后台更新对象索引。
     *
     * @param client   InfluxDB 客户端
     * @param database 数据库名称
     * @param acquired 是否已通过 {@link ShellQueryIndex#tryBeginDatabasesLoad()} 占用加载任务
     */
    private static void updateIndex(ShellInfluxdbClient client, String database, boolean acquired) {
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
                for (DBTable table : client.selectTables(client.tableParam(database, null, null, false))) {
                    tables.add(table.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.databases().clear();
                index.databases().addAll(databases);
                index.setDatabasesLoaded(true);
                index.use(database).clear();
                index.tables().addAll(tables);
                index.use(database).setLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Update influxdb query index failed", client, ex);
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
     * @param client InfluxDB 客户端
     */
    public static void refreshIndex(ShellInfluxdbClient client) {
        refreshIndex(client, client == null ? null : client.currentDatabase());
    }

    /**
     * 刷新指定数据库作用域的对象索引。
     *
     * @param client   InfluxDB 客户端
     * @param database 数据库名称
     */
    public static void refreshIndex(ShellInfluxdbClient client, String database) {
        connectionIndex(client).use(database).setLoaded(false);
        updateIndex(client, database, false);
    }

    /**
     * 刷新数据库索引。
     *
     * @param client InfluxDB 客户端
     */
    public static void refreshDatabases(ShellInfluxdbClient client) {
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
                logRefreshError("Refresh influxdb database query index failed", client, ex);
            }
        });
    }

    /**
     * 失效其它作用域的索引
     *
     * @param client 客户端
     */
    public static void invalidateOtherScopes(ShellInfluxdbClient client) {
        if (!isAvailable(client)) {
            return;
        }
        connectionIndex(client).invalidateOtherScopes();
    }

    /**
     * 刷新表索引。
     *
     * @param client InfluxDB 客户端
     */
    public static void refreshTables(ShellInfluxdbClient client) {
        refreshTables(client, client == null ? null : client.currentDatabase());
    }

    /**
     * 刷新指定数据库的表索引。
     *
     * @param client   InfluxDB 客户端
     * @param database 数据库名称
     */
    public static void refreshTables(ShellInfluxdbClient client, String database) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                DBTableSelectParam param = new DBTableSelectParam(database, null);
                List<String> tables = new ArrayList<>();
                for (DBTable table : client.selectTables(param)) {
                    tables.add(table.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.use(database).tables().clear();
                index.use(database).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh influxdb table query index failed", client, ex);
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
     * @param client InfluxDB 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<String, String, String, Object, Object, Object, Object> connectionIndex(ShellInfluxdbClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录刷新错误
     *
     * @param message 消息
     * @param client  客户端
     * @param ex      异常
     */
    private static void logRefreshError(String message, ShellInfluxdbClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
