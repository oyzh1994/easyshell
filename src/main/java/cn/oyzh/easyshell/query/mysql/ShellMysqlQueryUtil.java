package cn.oyzh.easyshell.query.mysql;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.easyshell.mysql.event.MysqlEvent;
import cn.oyzh.easyshell.mysql.function.MysqlFunction;
import cn.oyzh.easyshell.mysql.procedure.MysqlProcedure;
import cn.oyzh.easyshell.mysql.table.MysqlTable;
import cn.oyzh.easyshell.mysql.view.MysqlView;
import cn.oyzh.easyshell.util.mysql.ShellMysqlUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * mysql查询工具类
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMysqlQueryUtil {

    /**
     * 数据库
     */
    private static final List<MysqlDatabase> DB_DATABASES = new CopyOnWriteArrayList<>();

    /**
     * 表
     */
    private static final List<MysqlTable> DB_TABLES = new CopyOnWriteArrayList<>();

    /**
     * 视图
     */
    private static final List<MysqlView> DB_VIEWS = new CopyOnWriteArrayList<>();

    /**
     * 函数
     */
    private static final List<MysqlFunction> DB_FUNCTIONS = new CopyOnWriteArrayList<>();

    /**
     * 过程
     */
    private static final List<MysqlProcedure> DB_PROCEDURES = new CopyOnWriteArrayList<>();

    /**
     * 事件
     */
    private static final List<MysqlEvent> DB_EVENTS = new CopyOnWriteArrayList<>();

    /**
     * 字段
     */
    private static final List<MysqlColumn> DB_COLUMNS = new CopyOnWriteArrayList<>();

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
        return DB_TABLES;
    }

    /**
     * 获取视图列表
     *
     * @return 视图列表
     */
    public static List<MysqlView> getViews() {
        return DB_VIEWS;
    }

    /**
     * 获取函数列表
     *
     * @return 函数列表
     */
    public static List<MysqlFunction> getFunctions() {
        return DB_FUNCTIONS;
    }

    /**
     * 获取存储过程列表
     *
     * @return 存储过程列表
     */
    public static List<MysqlProcedure> getProcedures() {
        return DB_PROCEDURES;
    }

    /**
     * 获取事件列表
     *
     * @return 事件列表
     */
    public static List<MysqlEvent> getEvents() {
        return DB_EVENTS;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public static List<MysqlColumn> getColumns() {
        return DB_COLUMNS;
    }

    /**
     * 更新索引
     *
     * @param client 客户端
     */
    public static void updateIndex(ShellMysqlClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> refreshAll(client));
    }

    /**
     * 刷新查询索引。
     *
     * @param client 客户端
     */
    public static void refreshIndex(ShellMysqlClient client) {
        updateIndex(client);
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
                List<MysqlDatabase> databases = client.selectDatabases();
                List<MysqlTable> tables = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (MysqlDatabase database : databases) {
                    if (!ShellMysqlUtil.isInternalDatabase(database.getName())) {
                        tasks.add(() -> tables.addAll(client.selectTablesSimple(database.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_TABLES.clear();
                DB_TABLES.addAll(tables);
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
                List<MysqlDatabase> databases = client.selectDatabases();
                List<MysqlView> views = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (MysqlDatabase database : databases) {
                    if (!ShellMysqlUtil.isInternalDatabase(database.getName())) {
                        tasks.add(() -> views.addAll(client.selectViewsSimple(database.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_VIEWS.clear();
                DB_VIEWS.addAll(views);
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
                List<MysqlDatabase> databases = client.selectDatabases();
                List<MysqlFunction> functions = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (MysqlDatabase database : databases) {
                    if (!ShellMysqlUtil.isInternalDatabase(database.getName())) {
                        tasks.add(() -> functions.addAll(client.selectFunctionsSimple(database.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_FUNCTIONS.clear();
                DB_FUNCTIONS.addAll(functions);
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
                List<MysqlDatabase> databases = client.selectDatabases();
                List<MysqlProcedure> procedures = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (MysqlDatabase database : databases) {
                    if (!ShellMysqlUtil.isInternalDatabase(database.getName())) {
                        tasks.add(() -> procedures.addAll(client.selectProceduresSimple(database.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_PROCEDURES.clear();
                DB_PROCEDURES.addAll(procedures);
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
                List<MysqlDatabase> databases = client.selectDatabases();
                List<MysqlEvent> events = new CopyOnWriteArrayList<>();
                List<Runnable> tasks = new ArrayList<>();
                for (MysqlDatabase database : databases) {
                    if (!ShellMysqlUtil.isInternalDatabase(database.getName())) {
                        tasks.add(() -> events.addAll(client.selectEventsSimple(database.getName())));
                    }
                }
                ThreadUtil.submit(tasks);
                if (!isAvailable(client)) {
                    return;
                }
                DB_EVENTS.clear();
                DB_EVENTS.addAll(events);
            } catch (Exception ex) {
                logRefreshError("Refresh mysql event query index failed", client, ex);
            }
        });
    }

    private static void refreshAll(ShellMysqlClient client) {
        try {
            List<MysqlDatabase> databases = client.selectDatabases();
            List<MysqlTable> tables = new CopyOnWriteArrayList<>();
            List<MysqlView> views = new CopyOnWriteArrayList<>();
            List<MysqlFunction> functions = new CopyOnWriteArrayList<>();
            List<MysqlProcedure> procedures = new CopyOnWriteArrayList<>();
            List<MysqlEvent> events = new CopyOnWriteArrayList<>();
            List<Runnable> tasks = new ArrayList<>();
            for (MysqlDatabase database : databases) {
                if (!ShellMysqlUtil.isInternalDatabase(database.getName())) {
                    tasks.add(() -> tables.addAll(client.selectTablesSimple(database.getName())));
                    tasks.add(() -> views.addAll(client.selectViewsSimple(database.getName())));
                    tasks.add(() -> functions.addAll(client.selectFunctionsSimple(database.getName())));
                    tasks.add(() -> procedures.addAll(client.selectProceduresSimple(database.getName())));
                    tasks.add(() -> events.addAll(client.selectEventsSimple(database.getName())));
                }
            }
            ThreadUtil.submit(tasks);
            if (!isAvailable(client)) {
                return;
            }
            DB_DATABASES.clear();
            DB_DATABASES.addAll(databases);
            DB_TABLES.clear();
            DB_TABLES.addAll(tables);
            DB_VIEWS.clear();
            DB_VIEWS.addAll(views);
            DB_FUNCTIONS.clear();
            DB_FUNCTIONS.addAll(functions);
            DB_PROCEDURES.clear();
            DB_PROCEDURES.addAll(procedures);
            DB_EVENTS.clear();
            DB_EVENTS.addAll(events);
        } catch (Exception ex) {
            logRefreshError("Update mysql query index failed", client, ex);
        }
    }

    private static void logRefreshError(String message, ShellMysqlClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
