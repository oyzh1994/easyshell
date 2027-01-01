package cn.oyzh.easyshell.util.garnet;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.garnet.data.ShellGarnetDataExportController;
import cn.oyzh.easyshell.controller.garnet.data.ShellGarnetDataImportController;
import cn.oyzh.easyshell.controller.garnet.data.ShellGarnetDataTransportController;
import cn.oyzh.easyshell.controller.garnet.key.ShellGarnetKeyAddController;
import cn.oyzh.easyshell.controller.garnet.key.ShellGarnetKeyBatchOperationController;
import cn.oyzh.easyshell.controller.garnet.key.ShellGarnetKeyCopyController;
import cn.oyzh.easyshell.controller.garnet.key.ShellGarnetKeyMoveController;
import cn.oyzh.easyshell.controller.garnet.key.ShellGarnetKeyTTLController;
import cn.oyzh.easyshell.controller.garnet.row.ShellGarnetHashFieldAddController;
import cn.oyzh.easyshell.controller.garnet.row.ShellGarnetHylogElementsAddController;
import cn.oyzh.easyshell.controller.garnet.row.ShellGarnetListElementAddController;
import cn.oyzh.easyshell.controller.garnet.row.ShellGarnetSetMemberAddController;
import cn.oyzh.easyshell.controller.garnet.row.ShellGarnetStreamMessageAddController;
import cn.oyzh.easyshell.controller.garnet.row.ShellGarnetZSetCoordinateAddController;
import cn.oyzh.easyshell.controller.garnet.row.ShellGarnetZSetMemberAddController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.garnet.ShellGarnetKeyType;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetHashKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetListKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetSetKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetStringKeyTreeItem;
import cn.oyzh.easyshell.trees.garnet.key.ShellGarnetZSetKeyTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * shell页面工厂
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetViewFactory {

    /**
     * 添加键
     *
     * @param client  客户端
     * @param dbIndex db库节点
     * @param type    键类型
     */
    public static StageAdapter addKey(ShellGarnetClient client, Integer dbIndex, ShellGarnetKeyType type) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetKeyAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("type", type);
            adapter.setProp("client", client);
            adapter.setProp("dbIndex", dbIndex);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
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
    public static void batchOperation(ShellGarnetClient client, Integer dbIndex) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetKeyBatchOperationController.class, StageManager.getPrimaryStage());
            adapter.setProp("client", client);
            adapter.setProp("dbIndex", dbIndex);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 移动键
     *
     * @param treeItem 键节点
     * @return 页面
     */
    public static StageAdapter moveKey(ShellGarnetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetKeyMoveController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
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
    public static StageAdapter copyKey(ShellGarnetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetKeyCopyController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 键ttl
     *
     * @param treeItem 键节点
     */
    public static void ttlKey(ShellGarnetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetKeyTTLController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 添加zset坐标
     *
     * @param treeItem 键节点
     */
    public static StageAdapter zSetCoordinateAdd(ShellGarnetZSetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetZSetCoordinateAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加zset成员
     *
     * @param treeItem 键节点
     */
    public static StageAdapter zSetMemberAdd(ShellGarnetZSetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetZSetMemberAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加set成员
     *
     * @param treeItem 键节点
     */
    public static StageAdapter setMemberAdd(ShellGarnetSetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetSetMemberAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加hash字段
     *
     * @param treeItem 键节点
     */
    public static StageAdapter hashFieldAdd(ShellGarnetHashKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetHashFieldAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加list元素
     *
     * @param treeItem 键节点
     */
    public static StageAdapter listElementAdd(ShellGarnetListKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetListElementAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加stream消息
     *
     * @param treeItem 键节点
     */
    public static StageAdapter streamMessageAdd(ShellGarnetStreamKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetStreamMessageAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 添加hylog元素
     *
     * @param treeItem 键节点
     */
    public static StageAdapter hylogElementsAdd(ShellGarnetStringKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellGarnetHylogElementsAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("treeItem", treeItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 导入数据
     *
     * @param connect redis连接
     * @param dbIndex db索引
     */
    public static void importData(ShellConnect connect, Integer dbIndex) {
        try {
            Class<?> clazz = ShellGarnetDataImportController.class;
            if (StageManager.frontStage(clazz, "connect", connect)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("connect", connect);
            adapter.setProp("dbIndex", dbIndex);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 导出数据
     *
     * @param connect redis连接
     * @param dbIndex db索引
     */
    public static void exportData(ShellConnect connect, Integer dbIndex) {
        try {
            Class<?> clazz = ShellGarnetDataExportController.class;
            if (StageManager.frontStage(clazz, "connect", connect)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("connect", connect);
            adapter.setProp("dbIndex", dbIndex);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 传输数据
     *
     * @param connect redis连接
     * @param dbIndex db索引
     */
    public static void transportData(ShellConnect connect, Integer dbIndex) {
        try {
            Class<?> clazz = ShellGarnetDataTransportController.class;
            if (StageManager.frontStage(clazz, "sourceConnect", connect)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("sourceConnect", connect);
            adapter.setProp("dbIndex", dbIndex);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
