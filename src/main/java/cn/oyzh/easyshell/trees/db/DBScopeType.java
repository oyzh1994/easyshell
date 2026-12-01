package cn.oyzh.easyshell.trees.db;

/**
 * 数据库树作用域类型
 * <p>
 * 用于表达各数据库真实存在的层级差异，避免为对齐而虚构层级。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public enum DBScopeType {

    /**
     * 数据库层级，例如 MySQL、MariaDB
     */
    DATABASE,

    /**
     * 模式层级，例如 Oracle、PostgreSQL、SQL Server、DB2、达梦、H2
     */
    SCHEMA,

    /**
     * 无独立作用域层级，对象直接挂在根节点，例如 SQLite
     */
    FLAT
}
