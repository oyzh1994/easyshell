package cn.oyzh.easyshell.trees.db;

/**
 * 作用域持有者
 * <p>
 * 数据库树中能以「模式」或「数据库」身份提供作用域名称的节点。
 * 用于让公共节点在不感知具体方言的前提下获取所属作用域。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public interface DBScopeOwner {

    /**
     * 获取作用域名称（数据库名称或模式名称）
     *
     * @return 作用域名称
     */
    String scopeName();
}
