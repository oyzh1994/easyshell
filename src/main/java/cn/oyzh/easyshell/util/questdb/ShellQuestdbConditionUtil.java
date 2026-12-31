package cn.oyzh.easyshell.util.questdb;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBConditionManager;
import cn.oyzh.fx.db.condition.DBConditionUtil;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * QuestDB 查询条件工具。
 * <p>
 * 条件本身与方言无关（全部在 fx-db 的 {@code DBCondition} 体系中定义），
 * 这里用 {@link DBDialect#ACCESS} 注册一套条件并把节点读写委托给通用节点工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellQuestdbConditionUtil {

    static {
        ensureRegistered();
    }

    /**
     * 构造ShellQuestdbConditionUtil实例
     */
    private ShellQuestdbConditionUtil() {
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.QUESTDB, ShellQuestdbConditionUtil::init);
    }

    /**
     * 初始化条件集合
     */
    public static void init() {
        DBConditionUtil.init(DBDialect.QUESTDB);
    }

    /**
     * 生成条件值节点
     *
     * @param column    列
     * @param condition 条件
     * @return 节点列表
     */
    public static List<Node> generateNode(DBColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.QUESTDB).getFirst() : condition;
        List<Node> nodes = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            nodes.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node first = ShellQuestdbNodeUtil.generateNode(column, false);
            Node second = ShellQuestdbNodeUtil.generateNode(column, false);
            first.setDisable(!condition.isRequireCondition());
            second.setDisable(!condition.isRequireCondition());
            nodes.add(first);
            nodes.add(second);
        } else {
            Node node = ShellQuestdbNodeUtil.generateNode(column, false);
            node.setDisable(!condition.isRequireCondition());
            nodes.add(node);
        }
        return nodes;
    }

    /**
     * 设置节点值
     *
     * @param controls 节点列表
     * @param value    值
     */
    public static void setNodeVal(List<Node> controls, Object value) {
        for (int index = 0; index < controls.size(); index++) {
            if (value instanceof List<?> list) {
                ShellQuestdbNodeUtil.setNodeVal(controls.get(index), index < list.size() ? list.get(index) : null);
            } else {
                ShellQuestdbNodeUtil.setNodeVal(controls.get(index), value);
            }
        }
    }

    /**
     * 获取节点值
     *
     * @param controls 节点列表
     * @return 节点值
     * @throws Exception 异常
     */
    public static Object getNodeVal(List<Node> controls) throws Exception {
        if (CollectionUtil.isEmpty(controls)) {
            return null;
        }
        if (controls.size() == 1) {
            return DBNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> values = new ArrayList<>();
        for (Node control : controls) {
            values.add(DBNodeUtil.getNodeVal(control));
        }
        return values;
    }
}
