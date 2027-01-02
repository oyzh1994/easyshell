package cn.oyzh.easyshell.query.trino;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.query.ShellQueryIndex;
import cn.oyzh.easyshell.db.query.ShellQueryIndexes;
import cn.oyzh.easyshell.db.data.adapter.TrinoDataAdapter;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.object.TrinoSchema;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.fx.db.param.DBTableSelectParam;
import cn.oyzh.fx.db.param.DBViewSelectParam;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static cn.oyzh.easyshell.util.ShellClientUtil.isAvailable;

/**
 * Trino 查询补全索引。
 * <p>
 * 补全索引以当前 {@code catalog/schema} 作用域为采集范围，仅加载当前 catalog、当前 schema 下的对象；
 * Trino 为 catalog（库）→ schema（模式）两级结构，提示中展示模式列表与当前作用域的表/视图。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellTrinoQueryUtil {

    /**
     * 各连接的补全索引，键为连接对象 id
     */
    private static final ShellQueryIndexes<TrinoSchema, TrinoTable, TrinoView, Object, Object, Object, Object> INDEXES
            = new ShellQueryIndexes<>();

    private ShellTrinoQueryUtil() {
    }

    /**
     * 获取当前 catalog 下的模式列表
     *
     * @param connectId 连接标识
     * @return 模式列表
     */
    public static List<TrinoSchema> getSchemas(String connectId) {
        return INDEXES.index(connectId).databases();
    }

    /**
     * 获取当前作用域的表列表
     *
     * @param connectId 连接标识
     * @return 表列表
     */
    public static List<TrinoTable> getTables(String connectId) {
        return INDEXES.index(connectId).tables();
    }

    /**
     * 获取指定作用域的表列表
     *
     * @param connectId 连接标识
     * @param scope     作用域
     * @return 表列表
     */
    public static List<TrinoTable> getTables(String connectId, String scope) {
        return INDEXES.index(connectId).tables(scope);
    }

    /**
     * 获取当前作用域的视图列表
     *
     * @param connectId 连接标识
     * @return 视图列表
     */
    public static List<TrinoView> getViews(String connectId) {
        return INDEXES.index(connectId).views();
    }

    /**
     * 获取指定作用域的视图列表
     *
     * @param connectId 连接标识
     * @param scope     作用域
     * @return 视图列表
     */
    public static List<TrinoView> getViews(String connectId, String scope) {
        return INDEXES.index(connectId).views(scope);
    }

    /**
     * 释放指定连接的索引
     *
     * @param client Trino 客户端
     */
    public static void release(ShellTrinoClient client) {
        if (client != null) {
            INDEXES.release(client.iid());
        }
    }

    /**
     * 切换补全作用域并异步加载索引
     *
     * @param client 客户端
     * @param scope  作用域，格式为 {@code catalog/schema}
     */
    public static void useScope(ShellTrinoClient client, String scope) {
        if (!isAvailable(client)) {
            return;
        }
        String normalized = normalizeScope(client, scope);
        ShellQueryIndex.Scope<TrinoTable, TrinoView, Object, Object, Object, Object> index
                = connectionIndex(client).use(normalized);
        // CAS 占用加载任务：加载期间 isLoaded 恒为 false，避免快速输入重复启动加载线程
        if (!index.tryBeginLoad()) {
            return;
        }
        ThreadUtil.start(() -> {
            try {
                loadScope(client, normalized, index);
            } finally {
                index.endLoad();
            }
        });
    }

    /**
     * 首次补全时激活索引
     *
     * @param client Trino 客户端
     */
    public static void activateIndex(ShellTrinoClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String scope = defaultScope(client);
        ShellQueryIndex<TrinoSchema, TrinoTable, TrinoView, Object, Object, Object, Object> connectionIndex = connectionIndex(client);
        ShellQueryIndex.Scope<TrinoTable, TrinoView, Object, Object, Object, Object> index = connectionIndex.use(scope);
        if (!index.isLoaded()) {
            useScope(client, scope);
        }
    }

    /**
     * 绑定编辑器补全
     *
     * @param editor 编辑器
     * @param client 客户端
     */
    public static void bindCompletion(ShellQueryEditor editor, ShellTrinoClient client) {
        if (editor == null || !isAvailable(client)) {
            return;
        }
        String scope = defaultScope(client);
        editor.bindCompletion(client.iid(), scope,
                () -> activateIndex(client),
                () -> connectionIndex(client).scopeOf(scope).isLoaded());
    }

    /**
     * 加载作用域下的索引数据
     *
     * @param client 客户端
     * @param scope  作用域
     * @param index  作用域索引
     */
    private static void loadScope(ShellTrinoClient client, String scope,
                                  ShellQueryIndex.Scope<TrinoTable, TrinoView, Object, Object, Object, Object> index) {
        try {
            String catalog = TrinoDataAdapter.scopeDatabase(scope);
            String schema = TrinoDataAdapter.scopeSchema(scope);
            if (StringUtil.isBlank(catalog)) {
                catalog = client.currentDatabase();
            }
            if (StringUtil.isBlank(schema)) {
                schema = client.defaultSchema(catalog);
            }
            List<TrinoTable> tables = client.selectTables(new DBTableSelectParam(catalog, schema));
            List<TrinoView> views = client.selectViews(new DBViewSelectParam(catalog, schema, null));
            List<TrinoSchema> schemas = client.selectSchemas(catalog);
            if (!isAvailable(client)) {
                return;
            }
            index.clear();
            index.tables().addAll(tables);
            index.views().addAll(views);
            // 模式列表跟随当前 catalog
            connectionIndex(client).databases().clear();
            connectionIndex(client).databases().addAll(schemas);
            connectionIndex(client).setDatabasesLoaded(true);
            index.setLoaded(true);
        } catch (Exception ex) {
            logRefreshError("Update trino query index failed", client, ex);
        }
    }

    /**
     * 后台更新对象索引
     *
     * @param client Trino 客户端
     */
    public static void updateIndex(ShellTrinoClient client) {
        if (!isAvailable(client)) {
            return;
        }
        useScope(client, defaultScope(client));
    }

    /**
     * 刷新对象索引
     *
     * @param client Trino 客户端
     */
    public static void refreshIndex(ShellTrinoClient client) {
        if (!isAvailable(client)) {
            return;
        }
        String scope = defaultScope(client);
        ShellQueryIndex.Scope<TrinoTable, TrinoView, Object, Object, Object, Object> index = connectionIndex(client).use(scope);
        if (!index.isLoaded() && !index.tryBeginLoad()) {
            return;
        }
        try {
            loadScope(client, scope, index);
        } finally {
            if (index.isLoading()) {
                index.endLoad();
            }
        }
        invalidateOtherScopes(client);
    }

    /**
     * 刷新模式索引
     *
     * @param client Trino 客户端
     */
    public static void refreshDatabases(ShellTrinoClient client) {
        refreshIndex(client);
    }

    /**
     * 失效其它作用域的索引
     *
     * @param client 客户端
     */
    public static void invalidateOtherScopes(ShellTrinoClient client) {
        if (isAvailable(client)) {
            connectionIndex(client).invalidateOtherScopes();
        }
    }

    /**
     * 刷新表索引
     *
     * @param client Trino 客户端
     */
    public static void refreshTables(ShellTrinoClient client) {
        refreshIndex(client);
    }

    /**
     * 刷新视图索引
     *
     * @param client Trino 客户端
     */
    public static void refreshViews(ShellTrinoClient client) {
        refreshIndex(client);
    }

    private static String defaultScope(ShellTrinoClient client) {
        return TrinoDataAdapter.scopeName(client.currentDatabase(), client.currentSchema());
    }

    private static String normalizeScope(ShellTrinoClient client, String scope) {
        if (StringUtil.isBlank(scope)) {
            return defaultScope(client);
        }
        String catalog = TrinoDataAdapter.scopeDatabase(scope);
        String schema = TrinoDataAdapter.scopeSchema(scope);
        if (StringUtil.isBlank(catalog)) {
            catalog = client.currentDatabase();
        }
        if (StringUtil.isBlank(schema)) {
            schema = client.defaultSchema(catalog);
        }
        return TrinoDataAdapter.scopeName(catalog, schema);
    }

    /**
     * 获取连接索引
     *
     * @param connectId 连接标识
     * @return 连接索引
     */
    public static ShellQueryIndex<TrinoSchema, TrinoTable, TrinoView, Object, Object, Object, Object> index(String connectId) {
        return INDEXES.index(connectId);
    }

    private static ShellQueryIndex<TrinoSchema, TrinoTable, TrinoView, Object, Object, Object, Object> connectionIndex(ShellTrinoClient client) {
        return INDEXES.index(client.iid());
    }

    private static void logRefreshError(String message, ShellTrinoClient client, Exception ex) {
        if (isAvailable(client)) {
            JulLog.warn(message, ex);
        } else {
            JulLog.debug(message);
        }
    }
}
