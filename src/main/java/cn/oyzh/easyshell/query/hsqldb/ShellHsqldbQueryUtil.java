package cn.oyzh.easyshell.query.hsqldb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.easyshell.query.ShellQueryEditor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSchema;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Hsqldb 查询索引。
 * <p>
 * 补全索引用「连接对象id」隔离，每个连接各自一份索引，不同连接之间不会混用对象；
 * 索引按需创建，闲置一段时间后自动回收。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellHsqldbQueryUtil {

    /**
     * 各连接的补全索引，键为连接对象id
     */
    private static final ShellQueryIndexes<String, String, String, Object, Object, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    /**
     * 构造ShellHsqldbQueryUtil实例
     */
    private ShellHsqldbQueryUtil() {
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
     * @param client Hsqldb客户端
     */
    public static void release(ShellHsqldbClient client) {
        if (client != null) {
            INDEXES.release(client.iid());
        }
    }

    /**
     * 首次补全时激活索引，已加载的作用域不重复拉取。
     *
     * @param client Hsqldb客户端
     */
    public static void activateIndex(ShellHsqldbClient client) {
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
     * 为设计页的编辑器绑定补全上下文
     * <p>
     * Hsqldb 的设计页只持有模式节点，而查询页目标按根节点构造，无法直接转换，
     * 因此这里按连接直接给出补全索引的激活入口与就绪判断。
     *
     * @param editor 查询编辑器
     * @param client Hsqldb客户端
     */
    public static void bindCompletion(ShellQueryEditor editor, ShellHsqldbClient client) {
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
     * 后台更新对象索引。
     *
     * @param client Hsqldb客户端
     */
    public static void updateIndex(ShellHsqldbClient client) {
        updateIndex(client, false);
    }

    /**
     * 后台更新对象索引。
     *
     * @param client   客户端
     * @param acquired 是否已通过 {@link ShellQueryIndex#tryBeginDatabasesLoad()} 占用加载任务
     */
    private static void updateIndex(ShellHsqldbClient client, boolean acquired) {
        if (!isAvailable(client)) {
            if (acquired) {
                connectionIndex(client).endDatabasesLoad();
            }
            return;
        }
        ThreadUtil.start(() -> {
            try {
                List<String> databases = new ArrayList<>(client.databaseNames());
                // 旧实现：只加载 client.schema()（固定 PUBLIC）的对象；Hsqldb 是单库多模式方言，
                // 业务表常位于 DEMO 等自定义模式，导致补全候选一个表都没有。原文注释保留待清理。
//                List<String> tables = new ArrayList<>();
//                List<String> views = new ArrayList<>();
//                for (HsqldbTable table : client.<HsqldbTable>selectTables(null, client.schema())) {
//                    tables.add(table.getName());
//                }
//                for (HsqldbView view : client.<HsqldbView>selectViews(null, client.schema())) {
//                    views.add(view.getName());
//                }
                List<String> tables = new ArrayList<>();
                List<String> views = new ArrayList<>();
                for (String schema : userSchemas(client)) {
                    for (HsqldbTable table : client.<HsqldbTable>selectTables(null, schema)) {
                        tables.add(table.getName());
                    }
                    for (HsqldbView view : client.<HsqldbView>selectViews(null, schema)) {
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
                logRefreshError("Update hsqldb query index failed", client, ex);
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
     * @param client Hsqldb客户端
     */
    public static void refreshIndex(ShellHsqldbClient client) {
        updateIndex(client);
    }

    /**
     * 刷新数据库索引。
     *
     * @param client Hsqldb客户端
     */
    public static void refreshDatabases(ShellHsqldbClient client) {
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
                logRefreshError("Refresh hsqldb database query index failed", client, ex);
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
    public static void invalidateOtherScopes(ShellHsqldbClient client) {
        if (!isAvailable(client)) {
            return;
        }
        connectionIndex(client).invalidateOtherScopes();
    }

    /**
     * 刷新表索引。
     *
     * @param client Hsqldb客户端
     */
    public static void refreshTables(ShellHsqldbClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                // 旧实现：只取 client.schema()（固定 PUBLIC）；改为覆盖所有用户模式，原文注释保留待清理。
//                List<String> tables = new ArrayList<>();
//                for (HsqldbTable table : client.<HsqldbTable>selectTables(null, client.schema())) {
//                    tables.add(table.getName());
//                }
                List<String> tables = new ArrayList<>();
                for (String schema : userSchemas(client)) {
                    for (HsqldbTable table : client.<HsqldbTable>selectTables(null, schema)) {
                        tables.add(table.getName());
                    }
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.use(null).tables().clear();
                index.use(null).tables().addAll(tables);
            } catch (Exception ex) {
                logRefreshError("Refresh hsqldb table query index failed", client, ex);
            }
        });
    }

    /**
     * 刷新视图索引。
     *
     * @param client Hsqldb客户端
     */
    public static void refreshViews(ShellHsqldbClient client) {
        if (!isAvailable(client)) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                // 旧实现：只取 client.schema()（固定 PUBLIC）；改为覆盖所有用户模式，原文注释保留待清理。
//                List<String> views = new ArrayList<>();
//                for (HsqldbView view : client.<HsqldbView>selectViews(null, client.schema())) {
//                    views.add(view.getName());
//                }
                List<String> views = new ArrayList<>();
                for (String schema : userSchemas(client)) {
                    for (HsqldbView view : client.<HsqldbView>selectViews(null, schema)) {
                        views.add(view.getName());
                    }
                }
                if (!isAvailable(client)) {
                    return;
                }
                ShellQueryIndex<String, String, String, Object, Object, Object, Object> index = connectionIndex(client);
                index.use(null).views().clear();
                index.use(null).views().addAll(views);
            } catch (Exception ex) {
                logRefreshError("Refresh hsqldb view query index failed", client, ex);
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
     * 获取参与查询补全的用户模式列表。
     * <p>
     * Hsqldb 为单库多模式方言，业务对象常位于 PUBLIC 之外的自定义模式（如 DEMO）。
     * 补全索引按连接单作用域缓存，故这里汇总所有用户模式的对象；排除
     * INFORMATION_SCHEMA 等系统模式，避免系统表混入候选。目录读取失败时回退默认模式，
     * 保证索引至少能覆盖默认模式，不会因一次目录异常导致候选全空。
     *
     * @param client Hsqldb客户端
     * @return 用户模式名称列表
     */
    private static List<String> userSchemas(ShellHsqldbClient client) {
        List<String> schemas = new ArrayList<>();
        try {
            for (HsqldbSchema schema
                    : client.<HsqldbSchema>selectSchemas(null)) {
                String name = schema == null ? null : schema.getName();
                if (name == null || name.isBlank()) {
                    continue;
                }
                // 系统模式不参与业务对象补全
                if ("INFORMATION_SCHEMA".equalsIgnoreCase(name)) {
                    continue;
                }
                schemas.add(name);
            }
        } catch (Exception ex) {
            logRefreshError("Read hsqldb schemas for query index failed", client, ex);
        }
        if (schemas.isEmpty()) {
            schemas.add(client.schema());
        }
        return schemas;
    }

    /**
     * 获取连接索引
     *
     * @param client Hsqldb客户端
     * @return 连接索引
     */
    private static ShellQueryIndex<String, String, String, Object, Object, Object, Object> connectionIndex(ShellHsqldbClient client) {
        return INDEXES.index(client.iid());
    }

    /**
     * 记录Refresh错误
     *
     * @param message 消息
     * @param client 客户端
     * @param ex 异常
     */
    private static void logRefreshError(String message, ShellHsqldbClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
