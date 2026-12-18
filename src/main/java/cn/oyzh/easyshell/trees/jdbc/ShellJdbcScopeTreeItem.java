package cn.oyzh.easyshell.trees.jdbc;

import cn.oyzh.easyshell.jdbc.ShellJdbcClient;

/**
 * 通用 JDBC 作用域树节点标记。
 * <p>
 * 标准 JDBC 树按「库（catalog）→ 模式（schema）→ 表/视图等对象」分层，
 * 根节点、库节点、模式节点都可以作为查询与终端的作用域宿主，
 * 统一通过该接口暴露作用域维度，SQL 执行由 {@link ShellJdbcClient} 按库与模式处理。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public interface ShellJdbcScopeTreeItem {

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    ShellJdbcClient client();

    /**
     * 获取所属库名称
     *
     * @return 库名称
     */
    String dbName();

    /**
     * 获取所属模式名称
     *
     * @return 模式名称
     */
    String schema();
}
