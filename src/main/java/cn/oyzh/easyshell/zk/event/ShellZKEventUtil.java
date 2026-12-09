package cn.oyzh.easyshell.zk.event;

import cn.oyzh.easyshell.zk.util.ShellZKClientActionArgument;
import cn.oyzh.easyshell.zk.ShellZKClient;
import cn.oyzh.event.EventUtil;

import java.util.List;

/**
 * zk事件工具类，用于发布zookeeper相关事件
 *
 * @author oyzh
 * @since 2025-09-04
 */

public class ShellZKEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellZKEventUtil() {
    }

    // /**
    //  * 节点acl修改事件
    //  *
    //  * @param zkConnect zk连接
    //  */
    // public static void zkNodeACLUpdated(ShellConnect zkConnect, String nodePath) {
    //     ShellZKNodeACLUpdatedEvent event = new ShellZKNodeACLUpdatedEvent();
    //     event.data(zkConnect);
    //     event.setNodePath(nodePath);
    //     EventUtil.post(event);
    // }

    /**
     * 历史恢复事件
     *
     * @param client   zk客户端
     * @param nodePath 节点路径
     */
    public static void zkHistoryRestoreUpdated(ShellZKClient client, String nodePath) {
        ShellZKHistoryRestoreEvent event = new ShellZKHistoryRestoreEvent();
        event.data(client);
        event.setNodePath(nodePath);
        EventUtil.post(event);
    }

    /**
     * 客户端操作
     *
     * @param connectName 连接名称
     * @param action      操作
     */
    public static void zkClientAction(String connectName, String action) {
        ShellZKClientActionEvent event = new ShellZKClientActionEvent();
        event.data(connectName);
        event.setAction(action);
        EventUtil.postAsync(event);
    }

    /**
     * 客户端操作
     *
     * @param connectName 连接名称
     * @param action      操作
     * @param arguments   参数列表
     */
    public static void zkClientAction(String connectName, String action, List<ShellZKClientActionArgument> arguments) {
        ShellZKClientActionEvent event = new ShellZKClientActionEvent();
        event.data(connectName);
        event.setAction(action);
        event.arguments(arguments);
        EventUtil.postAsync(event);
    }

}
