package cn.oyzh.easyshell.query.oceanbase;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseDatabase;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseEvent;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseFunction;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseProcedure;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseView;

import java.util.List;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Oceanbase查询工具类
 * <p>
 * 补全索引用「连接对象id」隔离：每个连接各自一份索引，不同连接之间不会混用对象。
 * 索引以当前库为采集范围，仅加载当前库下的对象，不再加载其他库的数据；
 * 索引按需创建，连接打开时不预加载，闲置一段时间后自动回收。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOceanbaseQueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellOceanbaseQueryUtil() {
    }

    /**
     * 各连接的补全索引，键为连接对象id，闲置后自动回收
     */
    private static final ShellQueryIndexes<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
            OceanbaseProcedure, Object, OceanbaseEvent> INDEXES = new ShellQueryIndexes<>();

    /**
     * 获取数据库列表
     *
     * @param connectId 连接标识
     * @return 数据库列表
     */
    public static List<OceanbaseDatabase> getDatabases(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    /**
     * 获取表列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 表列表
     */
    public static List<OceanbaseTable> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    /**
     * 获取视图列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 视图列表
     */
    public static List<OceanbaseView> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    /**
     * 获取函数列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 函数列表
     */
    public static List<OceanbaseFunction> getFunctions(String connectId, String scope) {
        return INDEXES.index(connectId).functions(scope);
    }

    /**
     * 获取存储过程列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 存储过程列表
     */
    public static List<OceanbaseProcedure> getProcedures(String connectId, String scope) {
        return INDEXES.index(connectId).procedures(scope);
    }

    /**
     * 获取事件列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 事件列表
     */
    public static List<OceanbaseEvent> getEvents(String connectId, String scope) {
        return INDEXES.index(connectId).events(scope);
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<OceanbaseColumn> getColumns() {
        return List.of();
    }

    /**
     * 释放指定连接的索引
     *
     * @param client 客户端
     */
    public static void release(ShellOceanbaseClient client) {
        if (client != null) {
            INDEXES.release(client.iid());
        }
    }

    /**
     * 更新索引
     * <p>
     * 仅激活连接默认数据库的作用域，不加载其它对象；索引数据在真正补全时按需加载。
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        useScope(client, database(client));
    }

    /**
     * 切换索引作用域并加载
     * <p>
     * 仅加载当前库下的对象，已加载过的作用域不会重复加载。
     *
     * @param client   客户端
     * @param database 数据库名称
     */
    public static void useScope(ShellOceanbaseClient client, String database) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                OceanbaseProcedure, Object, OceanbaseEvent> index = connectionIndex(client);
        String scope = database == null ? index.currentScope() : database;
        ShellQueryIndex.Scope<OceanbaseTable, OceanbaseView, OceanbaseFunction,
                OceanbaseProcedure, Object, OceanbaseEvent> scopeIndex = index.use(scope);
        // CAS 占用加载任务：加载是异步的，期间 isLoaded 恒为 false，
        // 不能用 isLoaded 判重，否则快速输入会堆积大量 loadScope 线程打满连接池
        if (!scopeIndex.tryBeginLoad()) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                loadScope(client, index, scope, scopeIndex);
            } finally {
                scopeIndex.endLoad();
            }
        });
    }

    /**
     * 刷新查询索引。
     *
     * @param client 客户端
     */
    public static void refreshIndex(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                OceanbaseProcedure, Object, OceanbaseEvent> index = connectionIndex(client);
        String scope = currentScope(client, index);
        ShellQueryIndex.Scope<OceanbaseTable, OceanbaseView, OceanbaseFunction,
                OceanbaseProcedure, Object, OceanbaseEvent> scopeIndex = index.use(scope);
        ThreadUtil.start(() -> loadScope(client, index, scope, scopeIndex));
        // SQL DDL 可能作用于其它库/模式：当前作用域已全量刷新，其余作用域失效，
        // 下次激活时重新拉取，避免补全读到变更前的旧数据（对象「不出现」）
        invalidateOtherScopes(client);
    }

    /**
     * 刷新数据库索引。
     *
     * @param client 客户端
     */
    public static void refreshDatabases(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<OceanbaseDatabase> databases = client.selectDatabases();
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                        OceanbaseProcedure, Object, OceanbaseEvent> index = connectionIndex(client);
                index.databases().clear();
                index.databases().addAll(databases);
                index.setDatabasesLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Refresh oceanbase database query index failed", client, ex);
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
    public static void invalidateOtherScopes(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        connectionIndex(client).invalidateOtherScopes();
    }

    /**
     * 刷新表索引。
     *
     * @param client 客户端
     */
    public static void refreshTables(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                        OceanbaseProcedure, Object, OceanbaseEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<OceanbaseTable> tables = client.selectTablesSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.tables(database).clear();
                index.tables(database).addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh oceanbase table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                        OceanbaseProcedure, Object, OceanbaseEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<OceanbaseView> views = client.selectViewsSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.views(database).clear();
                index.views(database).addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh oceanbase view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                        OceanbaseProcedure, Object, OceanbaseEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<OceanbaseFunction> functions = client.selectFunctionsSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.functions(database).clear();
                index.functions(database).addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh oceanbase function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                        OceanbaseProcedure, Object, OceanbaseEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<OceanbaseProcedure> procedures = client.selectProceduresSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.procedures(database).clear();
                index.procedures(database).addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh oceanbase procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新事件索引。
     *
     * @param client 客户端
     */
    public static void refreshEvents(ShellOceanbaseClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                        OceanbaseProcedure, Object, OceanbaseEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<OceanbaseEvent> events = client.selectEventsSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.events(database).clear();
                index.events(database).addAll(events);
            } catch (Exception ex) {
                logRefreshError("Refresh oceanbase event query index failed", client, ex);
            }
        });
    }

    /**
     * 加载作用域下的索引数据
     *
     * @param client     客户端
     * @param index      连接索引
     * @param scope      作用域（数据库名称）
     * @param scopeIndex 作用域索引
     */
    private static void loadScope(ShellOceanbaseClient client,
                                  ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                                          OceanbaseProcedure, Object, OceanbaseEvent> index,
                                  String scope,
                                  ShellQueryIndex.Scope<OceanbaseTable, OceanbaseView, OceanbaseFunction,
                                          OceanbaseProcedure, Object, OceanbaseEvent> scopeIndex) {
        try {
            List<OceanbaseTable> tables = client.selectTablesSimple(scope, null);
            List<OceanbaseView> views = client.selectViewsSimple(scope, null);
            List<OceanbaseFunction> functions = client.selectFunctionsSimple(scope, null);
            List<OceanbaseProcedure> procedures = client.selectProceduresSimple(scope, null);
            List<OceanbaseEvent> events = client.selectEventsSimple(scope, null);
            List<OceanbaseDatabase> databases = index.isDatabasesLoaded() ? null : client.selectDatabases();
            if (!isAvailable(client)) {
                return;
            }
            scopeIndex.clear();
            scopeIndex.tables().addAll(tables);
            scopeIndex.views().addAll(views);
            scopeIndex.functions().addAll(functions);
            scopeIndex.procedures().addAll(procedures);
            scopeIndex.events().addAll(events);
            scopeIndex.setLoaded(true);
            // 库列表属于连接级数据，随作用域加载一次性补齐
            if (databases != null) {
                index.databases().clear();
                index.databases().addAll(databases);
                index.setDatabasesLoaded(true);
            }
        } catch (Exception ex) {
            logRefreshError("Update oceanbase query index failed", client, ex);
        }
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction, OceanbaseProcedure, Object, OceanbaseEvent> index(String connectId) {
        return INDEXES.index(connectId);
    }

    /**
     * 获取连接索引
     *
     * @param client 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
            OceanbaseProcedure, Object, OceanbaseEvent> connectionIndex(ShellOceanbaseClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 获取当前作用域，未激活时取连接默认数据库
     *
     * @param client 客户端
     * @param index  连接索引
     * @return 作用域（数据库名称）
     */
    private static String currentScope(ShellOceanbaseClient client,
                                       ShellQueryIndex<OceanbaseDatabase, OceanbaseTable, OceanbaseView, OceanbaseFunction,
                                               OceanbaseProcedure, Object, OceanbaseEvent> index) {
        String scope = index.currentScope();
        return scope == null ? database(client) : scope;
    }

    /**
     * 获取连接默认数据库
     *
     * @param client 客户端
     * @return 数据库名称
     */
    private static String database(ShellOceanbaseClient client) {
        return client.getShellConnect() == null ? null : client.getShellConnect().getDatabase();
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellOceanbaseClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
