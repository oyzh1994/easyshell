package cn.oyzh.easyshell.iris.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.util.iris.ShellIrisNodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBConditionManager;
import cn.oyzh.fx.db.condition.DBConditionUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * 条件工具类
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private IrisConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.IRIS, IrisConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        DBConditionUtil.init(DBDialect.IRIS);
    }

    /**
     * 生成节点
     *
     * @param column    字段
     * @param condition 条件
     * @return 节点
     */
    public static List<Node> generateNode(IrisColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.IRIS).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellIrisNodeUtil.generateNode(column, false);
            Node node2 = ShellIrisNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellIrisNodeUtil.generateNode(column, false);
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        }
        return list;
    }

    /**
     * 设置节点值
     *
     * @param controls 组件
     * @param value    值
     */
    public static void setNodeVal(List<Node> controls, Object value) {
        for (int i = 0; i < controls.size(); i++) {
            if (value instanceof List<?> list) {
                ShellIrisNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellIrisNodeUtil.setNodeVal(controls.get(i), value);
            }
        }
    }

    /**
     * 获取节点值
     *
     * @param controls 组件
     * @return 值
     * @throws Exception 异常
     */
    public static Object getNodeVal(List<Node> controls) throws Exception {
        if (CollectionUtil.isEmpty(controls)) {
            return null;
        }
        if (controls.size() == 1) {
            return ShellIrisNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellIrisNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
