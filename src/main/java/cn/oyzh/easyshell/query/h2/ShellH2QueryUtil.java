package cn.oyzh.easyshell.query.h2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.h2.table.H2Table;
import cn.oyzh.easyshell.h2.view.H2View;
import cn.oyzh.easyshell.h2.ShellH2Client;

import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * H2 查询索引。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public final class ShellH2QueryUtil {

    private static final Set<String> DATABASES = new CopyOnWriteArraySet<>();

    private static final Set<String> TABLES = new CopyOnWriteArraySet<>();

    private static final Set<String> VIEWS = new CopyOnWriteArraySet<>();

    /**
     * 构造ShellH2QueryUtil实例
     */
    private ShellH2QueryUtil() {
    }

    /**
     * 获取Databases
     *
     * @return 获取到的Databases
     */
    public static Set<String> getDatabases() {
        return Set.copyOf(DATABASES);
    }

    /**
     * 获取Tables
     *
     * @return 获取到的Tables
     */
    public static Set<String> getTables() {
        return Set.copyOf(TABLES);
    }

    /**
     * 获取Views
     *
     * @return 获取到的Views
     */
    public static Set<String> getViews() {
        return Set.copyOf(VIEWS);
    }

    /**
     * 后台更新对象索引。
     *
     * @param client H2客户端
     */
    public static void updateIndex(ShellH2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                Set<String> databases = new CopyOnWriteArraySet<>(client.databaseNames());
                Set<String> tables = new CopyOnWriteArraySet<>();
                Set<String> views = new CopyOnWriteArraySet<>();
                for (H2Table table : client.<H2Table>selectTables(null, client.schema())) {
                    tables.add(table.getName());
                }
                for (H2View view : client.<H2View>selectViews(null, client.schema())) {
                    views.add(view.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                DATABASES.clear();
                DATABASES.addAll(databases);
                TABLES.clear();
                TABLES.addAll(tables);
                VIEWS.clear();
                VIEWS.addAll(views);
            } catch (Exception ex) {
                logRefreshError("Update h2 query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新对象索引。
     *
     * @param client H2客户端
     */
    public static void refreshIndex(ShellH2Client client) {
        updateIndex(client);
    }

    /**
     * 刷新数据库索引。
     *
     * @param client H2客户端
     */
    public static void refreshDatabases(ShellH2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                Set<String> databases = new CopyOnWriteArraySet<>(client.databaseNames());
                if (!isAvailable(client)) {
                    return;
                }
                DATABASES.clear();
                DATABASES.addAll(databases);
            } catch (Exception ex) {
                logRefreshError("Refresh h2 database query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新表索引。
     *
     * @param client H2客户端
     */
    public static void refreshTables(ShellH2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                Set<String> tables = new CopyOnWriteArraySet<>();
                for (H2Table table : client.<H2Table>selectTables(null, client.schema())) {
                    tables.add(table.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                TABLES.clear();
                TABLES.addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh h2 table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client H2客户端
     */
    public static void refreshViews(ShellH2Client client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                Set<String> views = new CopyOnWriteArraySet<>();
                for (H2View view : client.<H2View>selectViews(null, client.schema())) {
                    views.add(view.getName());
                }
                if (!isAvailable(client)) {
                    return;
                }
                VIEWS.clear();
                VIEWS.addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh h2 view query index failed", client, ex);
            }
        });
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellH2Client client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
