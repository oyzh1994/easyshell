package cn.oyzh.easyshell.trees.db;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 数据库对象类型
 * <p>
 * 声明每类对象支持的菜单能力及顺序，叶子节点只需声明自身类型，
 * 菜单拼装由 {@link DBObjectMenuSupport} 统一完成。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public enum DBObjectKind {

    /**
     * 表
     */
    TABLE(DBObjectCapability.OPEN, DBObjectCapability.DESIGN, DBObjectCapability.RENAME,
            DBObjectCapability.CLEAR, DBObjectCapability.TRUNCATE, DBObjectCapability.DELETE,
            DBObjectCapability.SEPARATOR, DBObjectCapability.DUMP, DBObjectCapability.EXPORT,
            DBObjectCapability.CLONE, DBObjectCapability.INFO),

    /**
     * 视图
     */
    VIEW(DBObjectCapability.OPEN, DBObjectCapability.DESIGN, DBObjectCapability.RENAME,
            DBObjectCapability.DELETE, DBObjectCapability.SEPARATOR, DBObjectCapability.CLONE,
            DBObjectCapability.INFO),

    /**
     * 函数
     */
    FUNCTION(DBObjectCapability.DESIGN, DBObjectCapability.RENAME, DBObjectCapability.DELETE,
            DBObjectCapability.SEPARATOR, DBObjectCapability.CLONE, DBObjectCapability.INFO),

    /**
     * 存储过程
     */
    PROCEDURE(DBObjectCapability.DESIGN, DBObjectCapability.RENAME, DBObjectCapability.DELETE,
            DBObjectCapability.SEPARATOR, DBObjectCapability.CLONE, DBObjectCapability.INFO),

    /**
     * 事件
     */
    EVENT(DBObjectCapability.DESIGN, DBObjectCapability.RENAME, DBObjectCapability.DELETE,
            DBObjectCapability.SEPARATOR, DBObjectCapability.CLONE, DBObjectCapability.INFO),

    /**
     * 序列
     */
    SEQUENCE(DBObjectCapability.DESIGN, DBObjectCapability.RENAME, DBObjectCapability.DELETE,
            DBObjectCapability.SEPARATOR, DBObjectCapability.CLONE, DBObjectCapability.INFO),

    /**
     * 查询
     */
    QUERY(DBObjectCapability.OPEN, DBObjectCapability.RENAME, DBObjectCapability.DELETE,
            DBObjectCapability.CLONE);

    /**
     * 菜单能力集合（保持声明顺序）
     */
    private final List<DBObjectCapability> capabilities;

    DBObjectKind(DBObjectCapability... capabilities) {
        this.capabilities = Collections.unmodifiableList(Arrays.asList(capabilities));
    }

    /**
     * 获取菜单能力集合
     *
     * @return 菜单能力集合
     */
    public List<DBObjectCapability> capabilities() {
        return this.capabilities;
    }
}
