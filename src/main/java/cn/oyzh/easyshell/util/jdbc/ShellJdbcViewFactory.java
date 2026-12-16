package cn.oyzh.easyshell.util.jdbc;

import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;

/**
 * 通用 JDBC 兼容模式视图工厂。
 * <p>
 * 兼容模式只保留基础 JDBC 能力，数据导入/导出/转储/传输等高级数据工作流暂不提供。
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
     * 运行 SQL 文件
     *
     * @param client 客户端
     */
    public static void runSqlFile(ShellJdbcClient client) {
        MessageBox.warn(I18nHelper.operationNotSupport());
    }
}
