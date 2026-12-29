package cn.oyzh.easyshell.query.dolt;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.dolt.object.DoltDatabase;
import cn.oyzh.easyshell.dolt.object.DoltEvent;
import cn.oyzh.easyshell.dolt.object.DoltFunction;
import cn.oyzh.easyshell.dolt.object.DoltProcedure;
import cn.oyzh.easyshell.dolt.object.DoltTable;
import cn.oyzh.easyshell.dolt.object.DoltView;

import java.util.List;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Dolt查询工具类
 * <p>
 * 补全索引用「连接对象id」隔离：每个连接各自一份索引，不同连接之间不会混用对象。
 * 索引以当前库为采集范围，仅加载当前库下的对象，不再加载其他库的数据；
 * 索引按需创建，连接打开时不预加载，闲置一段时间后自动回收。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDoltQueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDoltQueryUtil() {
    }

    /**
     * 各连接的补全索引，键为连接对象id，闲置后自动回收
     */
    private static final ShellQueryIndexes<DoltDatabase, DoltTable, DoltView, DoltFunction,
            DoltProcedure, Object, DoltEvent> INDEXES = new ShellQueryIndexes<>();

    /**
     * 获取数据库列表
     *
     * @param connectId 连接标识
     * @return 数据库列表
     */
    public static List<DoltDatabase> getDatabases(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    /**
     * 获取表列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 表列表
     */
    public static List<DoltTable> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    /**
     * 获取视图列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 视图列表
     */
    public static List<DoltView> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    /**
     * 获取函数列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 函数列表
     */
    public static List<DoltFunction> getFunctions(String connectId, String scope) {
        return INDEXES.index(connectId).functions(scope);
    }

    /**
     * 获取存储过程列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 存储过程列表
     */
    public static List<DoltProcedure> getProcedures(String connectId, String scope) {
        return INDEXES.index(connectId).procedures(scope);
    }

    /**
     * 获取事件列表
     *
     * @param connectId 连接标识
     * @param scope     作用域（数据库名称）
     * @return 事件列表
     */
    public static List<DoltEvent> getEvents(String connectId, String scope) {
        return INDEXES.index(connectId).events(scope);
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<DoltColumn> getColumns() {
        return List.of();
    }

    /**
     * 释放指定连接的索引
     *
     * @param client 客户端
     */
    public static void release(ShellDoltClient client) {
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
    public static void updateIndex(ShellDoltClient client) {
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
    public static void useScope(ShellDoltClient client, String database) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                DoltProcedure, Object, DoltEvent> index = connectionIndex(client);
        String scope = database == null ? index.currentScope() : database;
        ShellQueryIndex.Scope<DoltTable, DoltView, DoltFunction,
                DoltProcedure, Object, DoltEvent> scopeIndex = index.use(scope);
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
    public static void refreshIndex(ShellDoltClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                DoltProcedure, Object, DoltEvent> index = connectionIndex(client);
        String scope = currentScope(client, index);
        ShellQueryIndex.Scope<DoltTable, DoltView, DoltFunction,
                DoltProcedure, Object, DoltEvent> scopeIndex = index.use(scope);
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
    public static void refreshDatabases(ShellDoltClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<DoltDatabase> databases = client.selectDatabases();
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                        DoltProcedure, Object, DoltEvent> index = connectionIndex(client);
                index.databases().clear();
                index.databases().addAll(databases);
                index.setDatabasesLoaded(true);
            } catch (Exception ex) {
                logRefreshError("Refresh dolt database query index failed", client, ex);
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
    public static void invalidateOtherScopes(ShellDoltClient client) {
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
    public static void refreshTables(ShellDoltClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                        DoltProcedure, Object, DoltEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<DoltTable> tables = client.selectTablesSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.tables(database).clear();
                index.tables(database).addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh dolt table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellDoltClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                        DoltProcedure, Object, DoltEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<DoltView> views = client.selectViewsSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.views(database).clear();
                index.views(database).addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh dolt view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellDoltClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                        DoltProcedure, Object, DoltEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<DoltFunction> functions = client.selectFunctionsSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.functions(database).clear();
                index.functions(database).addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh dolt function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellDoltClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                        DoltProcedure, Object, DoltEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<DoltProcedure> procedures = client.selectProceduresSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.procedures(database).clear();
                index.procedures(database).addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh dolt procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新事件索引。
     *
     * @param client 客户端
     */
    public static void refreshEvents(ShellDoltClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                        DoltProcedure, Object, DoltEvent> index = connectionIndex(client);
                String database = currentScope(client, index);
                List<DoltEvent> events = client.selectEventsSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                index.events(database).clear();
                index.events(database).addAll(events);
            } catch (Exception ex) {
                logRefreshError("Refresh dolt event query index failed", client, ex);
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
    private static void loadScope(ShellDoltClient client,
                                  ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                                          DoltProcedure, Object, DoltEvent> index,
                                  String scope,
                                  ShellQueryIndex.Scope<DoltTable, DoltView, DoltFunction,
                                          DoltProcedure, Object, DoltEvent> scopeIndex) {
        try {
            List<DoltTable> tables = client.selectTablesSimple(scope, null);
            List<DoltView> views = client.selectViewsSimple(scope, null);
            List<DoltFunction> functions = client.selectFunctionsSimple(scope, null);
            List<DoltProcedure> procedures = client.selectProceduresSimple(scope, null);
            List<DoltEvent> events = client.selectEventsSimple(scope, null);
            List<DoltDatabase> databases = index.isDatabasesLoaded() ? null : client.selectDatabases();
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
            logRefreshError("Update dolt query index failed", client, ex);
        }
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction, DoltProcedure, Object, DoltEvent> index(String connectId) {
        return INDEXES.index(connectId);
    }

    /**
     * 获取连接索引
     *
     * @param client 客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
            DoltProcedure, Object, DoltEvent> connectionIndex(ShellDoltClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 获取当前作用域，未激活时取连接默认数据库
     *
     * @param client 客户端
     * @param index  连接索引
     * @return 作用域（数据库名称）
     */
    private static String currentScope(ShellDoltClient client,
                                       ShellQueryIndex<DoltDatabase, DoltTable, DoltView, DoltFunction,
                                               DoltProcedure, Object, DoltEvent> index) {
        String scope = index.currentScope();
        return scope == null ? database(client) : scope;
    }

    /**
     * 获取连接默认数据库
     *
     * @param client 客户端
     * @return 数据库名称
     */
    private static String database(ShellDoltClient client) {
        return client.getShellConnect() == null ? null : client.getShellConnect().getDatabase();
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellDoltClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
