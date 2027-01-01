package cn.oyzh.easyshell.util.tendis;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.tendis.data.ShellTendisDataExportController;
import cn.oyzh.easyshell.controller.tendis.data.ShellTendisDataImportController;
import cn.oyzh.easyshell.controller.tendis.data.ShellTendisDataTransportController;
import cn.oyzh.easyshell.controller.tendis.key.ShellTendisKeyAddController;
import cn.oyzh.easyshell.controller.tendis.key.ShellTendisKeyBatchOperationController;
import cn.oyzh.easyshell.controller.tendis.key.ShellTendisKeyCopyController;
import cn.oyzh.easyshell.controller.tendis.key.ShellTendisKeyMoveController;
import cn.oyzh.easyshell.controller.tendis.key.ShellTendisKeyTTLController;
import cn.oyzh.easyshell.controller.tendis.row.ShellTendisHashFieldAddController;
import cn.oyzh.easyshell.controller.tendis.row.ShellTendisHylogElementsAddController;
import cn.oyzh.easyshell.controller.tendis.row.ShellTendisListElementAddController;
import cn.oyzh.easyshell.controller.tendis.row.ShellTendisSetMemberAddController;
import cn.oyzh.easyshell.controller.tendis.row.ShellTendisStreamMessageAddController;
import cn.oyzh.easyshell.controller.tendis.row.ShellTendisZSetCoordinateAddController;
import cn.oyzh.easyshell.controller.tendis.row.ShellTendisZSetMemberAddController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.easyshell.tendis.ShellTendisKeyType;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisHashKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisListKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisSetKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisStringKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisZSetKeyTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * shell页面工厂
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisViewFactory {

    /**
     * 添加键
     *
     * @param client  客户端
     * @param dbIndex db库节点
     * @param type    键类型
     */
    public static StageAdapter addKey(ShellTendisClient client, Integer dbIndex, ShellTendisKeyType type) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisKeyAddController.class, StageManager.getPrimaryStage());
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
    public static void batchOperation(ShellTendisClient client, Integer dbIndex) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisKeyBatchOperationController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter moveKey(ShellTendisKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisKeyMoveController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter copyKey(ShellTendisKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisKeyCopyController.class, StageManager.getPrimaryStage());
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
    public static void ttlKey(ShellTendisKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisKeyTTLController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter zSetCoordinateAdd(ShellTendisZSetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisZSetCoordinateAddController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter zSetMemberAdd(ShellTendisZSetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisZSetMemberAddController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter setMemberAdd(ShellTendisSetKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisSetMemberAddController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter hashFieldAdd(ShellTendisHashKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisHashFieldAddController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter listElementAdd(ShellTendisListKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisListElementAddController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter streamMessageAdd(ShellTendisStreamKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisStreamMessageAddController.class, StageManager.getPrimaryStage());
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
    public static StageAdapter hylogElementsAdd(ShellTendisStringKeyTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTendisHylogElementsAddController.class, StageManager.getPrimaryStage());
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
            Class<?> clazz = ShellTendisDataImportController.class;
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
            Class<?> clazz = ShellTendisDataExportController.class;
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
            Class<?> clazz = ShellTendisDataTransportController.class;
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
