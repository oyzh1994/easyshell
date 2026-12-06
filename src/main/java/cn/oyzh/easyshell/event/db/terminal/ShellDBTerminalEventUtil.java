package cn.oyzh.easyshell.event.db.terminal;

import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.event.EventUtil;

/**
 * 数据库终端事件工具
 *
 * @author oyzh
 * @since 2026-12-06
 */
public class ShellDBTerminalEventUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellDBTerminalEventUtil() {
    }

    /**
     * 终端打开事件
     *
     * @param dbItem 数据库节点
     */
    public static void terminalOpen(ShellDBTreeItem<?, ?> dbItem) {
        ShellDBTerminalOpenEvent event = new ShellDBTerminalOpenEvent();
        event.data(dbItem);
        EventUtil.post(event);
    }
}
