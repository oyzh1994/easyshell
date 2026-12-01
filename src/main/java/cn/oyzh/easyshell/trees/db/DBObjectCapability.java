package cn.oyzh.easyshell.trees.db;

/**
 * 数据库对象节点菜单能力
 * <p>
 * 以声明式能力替代各数据库叶子节点中重复的菜单拼装代码。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public enum DBObjectCapability {

    /**
     * 打开
     */
    OPEN,

    /**
     * 设计
     */
    DESIGN,

    /**
     * 重命名
     */
    RENAME,

    /**
     * 清空数据
     */
    CLEAR,

    /**
     * 清空数据并重置自增
     */
    TRUNCATE,

    /**
     * 删除
     */
    DELETE,

    /**
     * 分隔符
     */
    SEPARATOR,

    /**
     * 转储
     */
    DUMP,

    /**
     * 导出
     */
    EXPORT,

    /**
     * 克隆
     */
    CLONE,

    /**
     * 信息
     */
    INFO
}
