package cn.oyzh.easyshell.db2.condition;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.record.Db2RecordFilter;
import cn.oyzh.easyshell.util.db2.ShellDb2NodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBConditionManager;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * 条件工具类
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2ConditionUtil {

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.DB2, Db2ConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        DBConditionManager.putCondition(DBDialect.DB2, Db2ContainsCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NotContainsCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2EqCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2GtCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2LtCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NotEqCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NullCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NotNullCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2EmptyCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NotEmptyCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2LtEqCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2GtEqCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2InListCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NotInListCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2BetweenCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NotBetweenCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2StartWithCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2EndWithCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NotStartWithCondition.INSTANCE);
        DBConditionManager.putCondition(DBDialect.DB2, Db2NotEndWithCondition.INSTANCE);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<Db2RecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            Db2RecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.DB2))
//                        .append(" ")
//                        .append(condition)
//                        .append(" ");
//            }
//            if (i != filters.size() - 1) {
//                conditions.append(filter.getJoinSymbol()).append(" ");
//            }
//        }
//        return conditions.toString();
//    }

    /**
     * 是否in条件
     *
     * @param condition 条件
     * @return 结果
     */
    public static boolean isInCondition(Db2Condition condition) {
        return condition == Db2InListCondition.INSTANCE || condition == Db2NotInListCondition.INSTANCE;
    }

    /**
     * 是否介于条件
     *
     * @param condition 条件
     * @return 结果
     */
    public static boolean isBetweenCondition(Db2Condition condition) {
        return condition == Db2BetweenCondition.INSTANCE || condition == Db2NotBetweenCondition.INSTANCE;
    }

    /**
     * 生成节点
     *
     * @param column    字段
     * @param condition 条件
     * @return 节点
     */
    public static List<Node> generateNode(Db2Column column, Db2Condition condition) {
        condition = condition == null ? (Db2Condition) DBConditionManager.conditions(DBDialect.DB2).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (isBetweenCondition(condition)) {
            Node node1 = ShellDb2NodeUtil.generateNode(column, false);
            Node node2 = ShellDb2NodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellDb2NodeUtil.generateNode(column, false);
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
                ShellDb2NodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellDb2NodeUtil.setNodeVal(controls.get(i), value);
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
        if (controls == null || controls.isEmpty()) {
            return null;
        }
        if (controls.size() == 1) {
            return ShellDb2NodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellDb2NodeUtil.getNodeVal(control));
        }
        return list;
    }
}
