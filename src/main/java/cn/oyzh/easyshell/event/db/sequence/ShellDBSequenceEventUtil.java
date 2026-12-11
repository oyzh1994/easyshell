package cn.oyzh.easyshell.event.db.sequence;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.db.sequence.DBSequence;

/**
 * 数据库查询事件工具
 *
 * @author oyzh
 * @since 2026-12-04
 */
public class ShellDBSequenceEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBSequenceEventUtil() {
    }

    /**
     * 执行designSequence处理
     *
     * @param sequence 参数
     * @param dbItem   数据库Item
     */
    public static void designSequence(DBSequence sequence, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBSequenceDesignEvent event = new ShellDBSequenceDesignEvent();
        event.data(sequence);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 执行dropSequence处理
     *
     * @param treeItem 树Item
     */
    public static void dropSequence(ShellDBSequenceTreeItem<?> treeItem) {
        ShellDBSequenceDroppedEvent event = new ShellDBSequenceDroppedEvent();
        event.data(treeItem);
        EventUtil.postSync(event);
    }

    /**
     * 执行sequenceRenamed处理
     *
     * @param oldSequenceName 旧Sequence名称
     * @param newSequenceName newSequence名称
     * @param dbItem          数据库Item
     */
    public static void sequenceRenamed(String oldSequenceName, String newSequenceName, ShellDBSequenceTreeItem<?> dbItem) {
        ShellDBSequenceRenamedEvent event = new ShellDBSequenceRenamedEvent();
        event.setDbItem(dbItem);
        event.data(oldSequenceName);
        event.setNewSequenceName(newSequenceName);
        // 树节点随后会把对象名改为 newName，必须同步派发，否则按旧名定位的 tab 关不掉
        EventUtil.postSync(event);
    }


    /**
     * 新增序列事件
     *
     * @param sequence 序列对象
     * @param dbItem   数据库节点
     */
    public static void sequenceAdded(DBSequence sequence, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBSequenceAddedEvent event = new ShellDBSequenceAddedEvent();
        event.data(sequence);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }

    /**
     * 序列结构变更事件
     *
     * @param sequence 序列对象
     * @param dbItem   数据库节点
     */
    public static void sequenceAlerted(DBSequence sequence, ShellDBTreeItem<?, ?> dbItem) {
        ShellDBSequenceAlertedEvent event = new ShellDBSequenceAlertedEvent();
        event.data(sequence);
        event.setDbItem(dbItem);
        EventUtil.post(event);
    }
}
