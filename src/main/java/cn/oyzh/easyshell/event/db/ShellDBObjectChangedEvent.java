package cn.oyzh.easyshell.event.db;

import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库对象变更事件契约
 * <p>
 * 对象的新增、结构变更、重命名、删除对已打开的页面而言动作一致：刷新对象列表缓存。
 * 差异只在「哪种对象、哪个方言、什么动作」，订阅端按 {@link #dialect()} 过滤、
 * 按 {@link #objectKind()} 与 {@link #action()} 分派，不必为每种对象复制一份相同模板。
 * <p>
 * 覆盖范围是数据库对象的写操作事件：{@code *AddedEvent}、{@code *AlertedEvent}/{@code *UpdatedEvent}、
 * {@code *RenamedEvent}、{@code *DroppedEvent}。打开、关闭、设计、清空、截断等
 * 不改变对象定义的页面级动作不在本契约内。
 *
 * @author oyzh
 * @since 2026-12-06
 */
public interface ShellDBObjectChangedEvent {

    /**
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    DBDialect dialect();

    /**
     * 获取对象种类
     *
     * @return 对象种类
     */
    ShellDBObjectKind objectKind();

    /**
     * 获取变更动作
     *
     * @return 变更动作
     */
    ShellDBObjectAction action();
}
