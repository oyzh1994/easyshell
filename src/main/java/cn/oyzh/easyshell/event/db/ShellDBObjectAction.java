package cn.oyzh.easyshell.event.db;

/**
 * 数据库对象变更动作
 * <p>
 * 与 {@link ShellDBObjectKind} 组合成完整的变更语义：任何对象族的任何写操作
 * 都声明「哪种对象 + 什么动作」，订阅端据此判断缓存是失效还是增量更新，
 * 不必为每种对象、每种动作各写一份相同模板。
 *
 * @author oyzh
 * @since 2026-12-06
 */
public enum ShellDBObjectAction {

    /**
     * 新增
     */
    ADDED,

    /**
     * 结构变更
     */
    ALTERED,

    /**
     * 重命名
     */
    RENAMED,

    /**
     * 删除
     */
    DROPPED
}
