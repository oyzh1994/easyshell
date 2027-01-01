package cn.oyzh.easyshell.util.dragonfly;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.controller.dragonfly.data.ShellDragonflyDataExportController;
import cn.oyzh.easyshell.controller.dragonfly.data.ShellDragonflyDataImportController;
import cn.oyzh.easyshell.controller.dragonfly.data.ShellDragonflyDataTransportController;
import cn.oyzh.easyshell.controller.dragonfly.key.ShellDragonflyKeyAddController;
import cn.oyzh.easyshell.controller.dragonfly.key.ShellDragonflyKeyBatchOperationController;
import cn.oyzh.easyshell.controller.dragonfly.key.ShellDragonflyKeyCopyController;
import cn.oyzh.easyshell.controller.dragonfly.key.ShellDragonflyKeyMoveController;
import cn.oyzh.easyshell.controller.dragonfly.key.ShellDragonflyKeyTTLController;
import cn.oyzh.easyshell.controller.dragonfly.row.ShellDragonflyHashFieldAddController;
import cn.oyzh.easyshell.controller.dragonfly.row.ShellDragonflyHylogElementsAddController;
import cn.oyzh.easyshell.controller.dragonfly.row.ShellDragonflyListElementAddController;
import cn.oyzh.easyshell.controller.dragonfly.row.ShellDragonflySetMemberAddController;
import cn.oyzh.easyshell.controller.dragonfly.row.ShellDragonflyStreamMessageAddController;
import cn.oyzh.easyshell.controller.dragonfly.row.ShellDragonflyZSetCoordinateAddController;
import cn.oyzh.easyshell.controller.dragonfly.row.ShellDragonflyZSetMemberAddController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyKeyType;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyHashKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyListKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflySetKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyStringKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyZSetKeyTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * shell页面工厂
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyViewFactory {

    /**
     * 添加键
     *
     * @param client  客户端
     * @param dbIndex db库节点
     * @param type    键类型
     */
    public static StageAdapter addKey(ShellDragonflyClient client, Integer dbIndex, ShellDragonflyKeyType type) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyKeyAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("type", type);
            adapter.setProp("client", client);
            adapter.setProp("dbIndex", dbIndex);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 批量操作
     *
     * @param client  客户端
     * @param dbIndex db索引
     */
    public static void batchOperation(ShellDragonflyClient client, Integer dbIndex) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyKeyBatchOperationController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("dbIndex", dbIndex);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 移动键
     *
     * @param treeItem 键节点
     * @return 页面
     */
    public static StageAdapter moveKey(ShellDragonflyKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyKeyMoveController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 复制键
     *
     * @param treeItem 键节点
     * @return 页面
     */
    public static StageAdapter copyKey(ShellDragonflyKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyKeyCopyController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 键ttl
     *
     * @param treeItem 键节点
     */
    public static void ttlKey(ShellDragonflyKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyKeyTTLController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 添加zset坐标
     *
     * @param treeItem 键节点
     */
    public static StageAdapter zSetCoordinateAdd(ShellDragonflyZSetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyZSetCoordinateAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加zset成员
     *
     * @param treeItem 键节点
     */
    public static StageAdapter zSetMemberAdd(ShellDragonflyZSetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyZSetMemberAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加set成员
     *
     * @param treeItem 键节点
     */
    public static StageAdapter setMemberAdd(ShellDragonflySetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflySetMemberAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加hash字段
     *
     * @param treeItem 键节点
     */
    public static StageAdapter hashFieldAdd(ShellDragonflyHashKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyHashFieldAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加list元素
     *
     * @param treeItem 键节点
     */
    public static StageAdapter listElementAdd(ShellDragonflyListKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyListElementAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加stream消息
     *
     * @param treeItem 键节点
     */
    public static StageAdapter streamMessageAdd(ShellDragonflyStreamKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyStreamMessageAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加hylog元素
     *
     * @param treeItem 键节点
     */
    public static StageAdapter hylogElementsAdd(ShellDragonflyStringKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDragonflyHylogElementsAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 导入数据
     *
     * @param connect dragonfly连接
     * @param dbIndex db索引
     */
    public static void importData(ShellConnect connect, Integer dbIndex) {
        try {
            Class<?> clazz = ShellDragonflyDataImportController.class;
            if (StageManager.frontStage(clazz, "connect", connect)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("connect", connect);
            adapter.setProp("dbIndex", dbIndex);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 导出数据
     *
     * @param connect dragonfly连接
     * @param dbIndex db索引
     */
    public static void exportData(ShellConnect connect, Integer dbIndex) {
        try {
            Class<?> clazz = ShellDragonflyDataExportController.class;
            if (StageManager.frontStage(clazz, "connect", connect)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("connect", connect);
            adapter.setProp("dbIndex", dbIndex);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 传输数据
     *
     * @param connect dragonfly连接
     * @param dbIndex db索引
     */
    public static void transportData(ShellConnect connect, Integer dbIndex) {
        try {
            Class<?> clazz = ShellDragonflyDataTransportController.class;
            if (StageManager.frontStage(clazz, "sourceConnect", connect)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("sourceConnect", connect);
            adapter.setProp("dbIndex", dbIndex);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyViewFactory.", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
