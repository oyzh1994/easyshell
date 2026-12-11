package cn.oyzh.easyshell.event.db.index;

import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.index.DBIndex;

/**
 * 索引事件工具类
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellDBIndexEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBIndexEventUtil() {
    }

    /**
     * 索引设计事件
     *
     * @param target 索引设计目标
     * @param index  索引
     */
    public static void designIndex(ShellIndexTarget target, DBIndex index) {
        ShellDBIndexDesignEvent event = new ShellDBIndexDesignEvent();
        event.data(index);
        event.setTarget(target);
        EventUtil.post(event);
    }

    /**
     * 索引删除事件
     *
     * @param target 索引设计目标
     * @param index  索引
     */
    public static void dropIndex(ShellIndexTarget target, DBIndex index) {
        ShellDBIndexDroppedEvent event = new ShellDBIndexDroppedEvent();
        event.data(index);
        event.setTarget(target);
        EventUtil.postSync(event);
    }

    /**
     * 索引重命名事件
     *
     * @param target  索引设计目标
     * @param index   索引
     * @param newName 新索引名称
     */
    public static void renameIndex(ShellIndexTarget target, DBIndex index, String newName) {
        ShellDBIndexRenamedEvent event = new ShellDBIndexRenamedEvent();
        event.data(index);
        event.setTarget(target);
        event.setOldName(index == null ? null : index.getName());
        event.setNewName(newName);
        // 树节点随后会把对象名改为 newName，必须同步派发，否则按旧名定位的 tab 关不掉
        EventUtil.postSync(event);
    }

    /**
     * 索引已新增事件
     *
     * @param target 索引设计目标
     * @param index  索引
     */
    public static void indexAdded(ShellIndexTarget target, DBIndex index) {
        ShellDBIndexAddedEvent event = new ShellDBIndexAddedEvent();
        event.data(index);
        event.setTarget(target);
        EventUtil.post(event);
    }

    /**
     * 索引结构变更事件
     *
     * @param target 索引设计目标
     * @param index  索引
     */
    public static void indexAlerted(ShellIndexTarget target, DBIndex index) {
        ShellDBIndexAlertedEvent event = new ShellDBIndexAlertedEvent();
        event.data(index);
        event.setTarget(target);
        EventUtil.post(event);
    }
}
