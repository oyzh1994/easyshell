package cn.oyzh.easyshell.db.terminal;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.terminal.DBTerminalPane;

/**
 * 数据库终端目标。
 * <p>
 * 各数据库共用同一个终端标签页，方言差异（终端面板创建、客户端类型、作用域名称）
 * 全部由本接口承载，实现见 {@link ShellTerminalTargets}。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public interface ShellTerminalTarget {

    /**
     * 获取目标来源对象（数据库或模式树节点），用于标签页去重。
     *
     * @return 来源对象
     */
    Object source();

    /**
     * 获取数据库方言。
     *
     * @return 方言
     */
    DBDialect getDialect();

    /**
     * 获取数据库客户端。
     *
     * @return 客户端
     */
    ShellBaseClient client();

    /**
     * 获取连接信息。
     *
     * @return 连接信息
     */
    ShellConnect connect();

    /**
     * 获取作用域名称（数据库名称或模式名称）。
     *
     * @return 作用域名称
     */
    String scope();

    /**
     * 获取所属数据库名称。
     * <p>
     * 库与模式分层的数据库（如 PostgreSQL）在模式终端下需要额外的库上下文，
     * 其余数据库无库维度，返回 {@code null}。
     *
     * @return 数据库名称
     */
    default String database() {
        return null;
    }

    /**
     * 获取连接名称。
     *
     * @return 连接名称
     */
    String connectName();

    /**
     * 创建并初始化方言终端面板。
     *
     * @return 终端面板
     */
    DBTerminalPane newTerminalPane();
}
