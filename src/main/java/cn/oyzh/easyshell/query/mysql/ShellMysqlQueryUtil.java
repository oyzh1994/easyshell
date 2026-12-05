package cn.oyzh.easyshell.query.mysql;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.easyshell.mysql.event.MysqlEvent;
import cn.oyzh.easyshell.mysql.function.MysqlFunction;
import cn.oyzh.easyshell.mysql.procedure.MysqlProcedure;
import cn.oyzh.easyshell.mysql.table.MysqlTable;
import cn.oyzh.easyshell.mysql.view.MysqlView;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Mysql查询工具类
 * <p>
 * 补全索引以当前库为采集范围：仅加载当前库下的对象，不再加载其他库的数据。
 * 两层结构下展示库列表，不展示模式列表。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlQueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellMysqlQueryUtil() {
    }

    /**
     * 补全索引
     */
    private static final ShellQueryIndex<MysqlTable, MysqlView, MysqlFunction,
            MysqlProcedure, Object, MysqlEvent> INDEX = new ShellQueryIndex<>();

    /**
     * 数据库列表
     */
    private static final List<MysqlDatabase> DB_DATABASES = new CopyOnWriteArrayList<>();

    /**
     * 获取数据库列表
     *
     * @return 数据库列表
     */
    public static List<MysqlDatabase> getDatabases() {
        return DB_DATABASES;
    }

    /**
     * 获取表列表
     *
     * @return 表列表
     */
    public static List<MysqlTable> getTables() {
        return INDEX.tables();
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<MysqlView> getViews() {
        return INDEX.views();
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<MysqlFunction> getFunctions() {
        return INDEX.functions();
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<MysqlProcedure> getProcedures() {
        return INDEX.procedures();
    }

    /**
     * 获取事件列表
     *
     * @return 事件列表
     */
    public static List<MysqlEvent> getEvents() {
        return INDEX.events();
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<MysqlColumn> getColumns() {
        return List.of();
    }

    /**
     * 更新索引
     * <p>
     * 以连接配置的数据库作为索引作用域。
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String database = client.getShellConnect() == null ? null : client.getShellConnect().getDatabase();
        useScope(client, database);
    }

    /**
     * 切换索引作用域并加载
     * <p>
     * 仅加载当前库下的对象，已加载过的作用域不会重复加载。
     *
     * @param client   客户端
     * @param database 数据库名称
     */
    public static void useScope(ShellMysqlClient client, String database) {
        if (!isAvailable(client)) {
            return;
        }
        ShellQueryIndex.Scope<MysqlTable, MysqlView, MysqlFunction,
                MysqlProcedure, Object, MysqlEvent> index = INDEX.use(database);
        if (index.isLoaded()) {
            return;
        }
        ThreadUtil.start(() -> loadScope(client, database, index));
    }

    /**
     * 刷新查询索引。
     *
     * @param client 客户端
     */
    public static void refreshIndex(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String database = INDEX.currentScope();
        ShellQueryIndex.Scope<MysqlTable, MysqlView, MysqlFunction,
                MysqlProcedure, Object, MysqlEvent> index = INDEX.use(database);
        ThreadUtil.start(() -> loadScope(client, database, index));
    }

    /**
     * 刷新数据库索引。
     *
     * @param client 客户端
     */
    public static void refreshDatabases(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<MysqlDatabase> databases = client.selectDatabases();
                if (!isAvailable(client)) {
                    return;
                }
                DB_DATABASES.clear();
                DB_DATABASES.addAll(databases);
            } catch (Exception ex) {
                logRefreshError("Refresh mysql database query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新表索引。
     *
     * @param client 客户端
     */
    public static void refreshTables(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = INDEX.currentScope();
                List<MysqlTable> tables = client.selectTablesSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.tables().clear();
                INDEX.tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh mysql table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client 客户端
     */
    public static void refreshViews(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = INDEX.currentScope();
                List<MysqlView> views = client.selectViewsSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.views().clear();
                INDEX.views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh mysql view query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新函数索引。
     *
     * @param client 客户端
     */
    public static void refreshFunctions(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = INDEX.currentScope();
                List<MysqlFunction> functions = client.selectFunctionsSimple(database,null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.functions().clear();
                INDEX.functions().addAll(functions);
            } catch (Exception ex) {
                logRefreshError("Refresh mysql function query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新过程索引。
     *
     * @param client 客户端
     */
    public static void refreshProcedures(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = INDEX.currentScope();
                List<MysqlProcedure> procedures = client.selectProceduresSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.procedures().clear();
                INDEX.procedures().addAll(procedures);
            } catch (Exception ex) {
                logRefreshError("Refresh mysql procedure query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新事件索引。
     *
     * @param client 客户端
     */
    public static void refreshEvents(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                String database = INDEX.currentScope();
                List<MysqlEvent> events = client.selectEventsSimple(database, null);
                if (!isAvailable(client)) {
                    return;
                }
                INDEX.events().clear();
                INDEX.events().addAll(events);
            } catch (Exception ex) {
                logRefreshError("Refresh mysql event query index failed", client, ex);
            }
        });
    }

    /**
     * 加载作用域下的索引数据
     *
     * @param client   客户端
     * @param database 数据库名称
     * @param index    作用域索引
     */
    private static void loadScope(ShellMysqlClient client, String database,
                                  ShellQueryIndex.Scope<MysqlTable, MysqlView, MysqlFunction,
                                          MysqlProcedure, Object, MysqlEvent> index) {
        try {
            List<MysqlTable> tables = client.selectTablesSimple(database, null);
            List<MysqlView> views = client.selectViewsSimple(database, null);
            List<MysqlFunction> functions = client.selectFunctionsSimple(database,null);
            List<MysqlProcedure> procedures = client.selectProceduresSimple(database, null);
            List<MysqlEvent> events = client.selectEventsSimple(database, null);
            if (!isAvailable(client)) {
                return;
            }
            index.clear();
            index.tables().addAll(tables);
            index.views().addAll(views);
            index.functions().addAll(functions);
            index.procedures().addAll(procedures);
            index.events().addAll(events);
            index.setLoaded(true);
        } catch (Exception ex) {
            logRefreshError("Update mysql query index failed", client, ex);
        }
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellMysqlClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
