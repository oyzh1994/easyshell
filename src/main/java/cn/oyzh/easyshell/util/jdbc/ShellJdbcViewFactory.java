package cn.oyzh.easyshell.util.jdbc;

import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;

/**
 * 通用 JDBC 兼容模式视图工厂。
 * <p>
 * 兼容模式保留与方言无关的基础能力：SQL 查询与执行、表/视图记录编辑、运行 SQL 文件、
 * 数据导入/导出与终端；转储/传输等依赖方言对象模型的工作流暂不提供。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public final class ShellJdbcViewFactory {

    /**
     * 构造ShellJdbcViewFactory实例
     */
    private ShellJdbcViewFactory() {
    }

    /**
     * 运行 SQL 文件（使用当前连接作用域）
     *
     * @param client 客户端
     */
    public static void runSqlFile(ShellJdbcClient client) {
        runSqlFile(client, ShellJdbcHelper.currentScope(client));
    }

    /**
     * 运行 SQL 文件（指定作用域）
     * <p>
     * 运行 SQL 文件与具体数据库类型无关，复用统一的数据工作流运行文件页面；
     * 页面通过 {@link cn.oyzh.easyshell.db.data.adapter.JdbcDataAdapter} 解析作用域并执行脚本。
     *
     * @param client 客户端
     * @param scope  作用域名称（库名或「库.模式」），可为空
     */
    public static void runSqlFile(ShellJdbcClient client, String scope) {
        ShellDataViewFactory.runFile(client, scope);
    }

    /**
     * 导出表或视图数据
     *
     * @param client      客户端
     * @param scope       作用域名称（库名或「库.模式」）
     * @param tableName   表/视图名称，可为空
     * @param viewObjects 是否按视图对象导出
     */
    public static void exportData(ShellJdbcClient client, String scope, String tableName, boolean viewObjects) {
        ShellDataViewFactory.exportData(client, scope, tableName, 0, null, viewObjects);
    }

    /**
     * 导出查询结果
     *
     * @param client      客户端
     * @param scope       作用域名称（库名或「库.模式」）
     * @param exportMode  导出模式（1 为查询导出）
     * @param exportTable 导出对象
     */
    public static void exportData(ShellJdbcClient client, String scope, int exportMode, ShellDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, scope, null, exportMode, exportTable);
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param scope  作用域名称（库名或「库.模式」）
     */
    public static void importData(ShellJdbcClient client, String scope) {
        ShellDataViewFactory.importData(client, scope);
    }
}
