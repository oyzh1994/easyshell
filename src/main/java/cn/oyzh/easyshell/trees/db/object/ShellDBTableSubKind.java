package cn.oyzh.easyshell.trees.db.object;

/**
 * 表节点下的子对象类型
 * <p>
 * 字段、索引、外键、触发器、检查约束统一由该枚举描述其展示顺序、表设计页签与文案键。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public enum ShellDBTableSubKind {

    /**
     * 字段
     */
    FIELD("columnTab", "base.fields"),

    /**
     * 索引
     */
    INDEX("indexTab", "base.indexes"),

    /**
     * 外键
     */
    FOREIGN_KEY("foreignKeyTab", "base.foreignKeys"),

    /**
     * 触发器
     */
    TRIGGER("triggerTab", "base.triggers"),

    /**
     * 检查约束
     */
    CHECK("checkTab", "base.checks");

    /**
     * 表设计页签标识
     */
    private final String tabId;

    /**
     * 国际化文案键
     */
    private final String labelKey;

    /**
     * 构造表节点子对象类型
     *
     * @param tabId    表设计页签标识
     * @param labelKey 国际化文案键
     */
    ShellDBTableSubKind(String tabId, String labelKey) {
        this.tabId = tabId;
        this.labelKey = labelKey;
    }

    /**
     * 获取表设计页签标识
     *
     * @return 页签标识
     */
    public String tabId() {
        return this.tabId;
    }

    /**
     * 获取国际化文案键
     *
     * @return 文案键
     */
    public String labelKey() {
        return this.labelKey;
    }
}
