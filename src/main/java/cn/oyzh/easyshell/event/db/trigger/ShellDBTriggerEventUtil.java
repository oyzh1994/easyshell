package cn.oyzh.easyshell.event.db.trigger;

import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.event.EventUtil;

/**
 * 触发器事件工具类
 *
 * @author oyzh
 * @since 2026-11-28
 */
public class ShellDBTriggerEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBTriggerEventUtil() {
    }

    /**
     * 触发器设计事件
     *
     * @param target  触发器设计目标
     * @param trigger 触发器
     */
    public static void designTrigger(ShellTriggerTarget target, DBTrigger trigger) {
        ShellDBTriggerDesignEvent event = new ShellDBTriggerDesignEvent();
        event.data(trigger);
        event.setTarget(target);
        EventUtil.post(event);
    }

    /**
     * 触发器删除事件
     *
     * @param target  触发器设计目标
     * @param trigger 触发器
     */
    public static void dropTrigger(ShellTriggerTarget target, DBTrigger trigger) {
        ShellDBTriggerDroppedEvent event = new ShellDBTriggerDroppedEvent();
        event.data(trigger);
        event.setTarget(target);
        EventUtil.postSync(event);
    }

    /**
     * 触发器重命名事件
     *
     * @param target  触发器设计目标
     * @param trigger 触发器
     * @param newName 新触发器名称
     */
    public static void renameTrigger(ShellTriggerTarget target, DBTrigger trigger, String newName) {
        ShellDBTriggerRenamedEvent event = new ShellDBTriggerRenamedEvent();
        event.data(trigger);
        event.setTarget(target);
        event.setOldName(trigger == null ? null : trigger.getName());
        event.setNewName(newName);
        // 树节点随后会把对象名改为 newName，必须同步派发，否则按旧名定位的 tab 关不掉
        EventUtil.postSync(event);
    }

    /**
     * 触发器已新增事件
     *
     * @param target  触发器设计目标
     * @param trigger 触发器
     */
    public static void triggerAdded(ShellTriggerTarget target, DBTrigger trigger) {
        ShellDBTriggerAddedEvent event = new ShellDBTriggerAddedEvent();
        event.data(trigger);
        event.setTarget(target);
        EventUtil.post(event);
    }

    /**
     * 触发器结构变更事件
     *
     * @param target  触发器设计目标
     * @param trigger 触发器
     */
    public static void triggerAlerted(ShellTriggerTarget target, DBTrigger trigger) {
        ShellDBTriggerAlertedEvent event = new ShellDBTriggerAlertedEvent();
        event.data(trigger);
        event.setTarget(target);
        EventUtil.post(event);
    }
}
