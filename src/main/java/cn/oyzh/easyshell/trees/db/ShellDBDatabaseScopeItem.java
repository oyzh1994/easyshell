package cn.oyzh.easyshell.trees.db;

/**
 * 数据库层级标记
 * <p>
 * 供没有独立数据库节点、但需要向子节点提供库名称的树使用（如 H2 单库多模式）。
 * 实现该接口的节点会作为 {@link ShellDBTreeItem#dbName()} 的查找依据。
 *
 * @author oyzh
 * @since 2026-12-05
 */
public interface ShellDBDatabaseScopeItem {

    /**
     * 获取数据库名称
     *
     * @return 数据库名称
     */
    String databaseName();
}
