package cn.oyzh.easyshell.trees.db;

/**
 * 数据库作用域标记
 * <p>
 * 仅用于标记根节点、数据库节点与模式节点，供作用域名称沿父链查找，
 * 不承载任何业务逻辑。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public interface ShellDBScopeItem {

    /**
     * 获取作用域名称
     *
     * @return 作用域名称
     */
    String scopeName();
}
