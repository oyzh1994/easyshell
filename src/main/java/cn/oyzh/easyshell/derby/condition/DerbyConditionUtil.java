package cn.oyzh.easyshell.derby.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.util.derby.ShellDerbyNodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBConditionManager;
import cn.oyzh.fx.db.condition.DBConditionUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * Derby 查询条件工具。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class DerbyConditionUtil {

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.DERBY, DerbyConditionUtil::init);
    }

    /**
     * 构造DerbyConditionUtil实例
     */
    private DerbyConditionUtil() {
    }

    /**
     * 初始化
     */
    public static void init() {
        //for (DBCondition condition : List.of(
        //        DBContainsCondition.of(DBDialect.DERBY),
        //        DBNotContainsCondition.of(DBDialect.DERBY),
        //        DBEqCondition.of(DBDialect.DERBY),
        //        DBNotEqCondition.of(DBDialect.DERBY),
        //        DBGtCondition.of(DBDialect.DERBY),
        //        DBGtEqCondition.of(DBDialect.DERBY),
        //        DBLtEqCondition.of(DBDialect.DERBY),
        //        DBLtCondition.of(DBDialect.DERBY),
        //        DBNullCondition.of(DBDialect.DERBY),
        //        DBNotNullCondition.of(DBDialect.DERBY),
        //        DBEmptyCondition.of(DBDialect.DERBY),
        //        DBNotEmptyCondition.of(DBDialect.DERBY),
        //        DBInListCondition.of(DBDialect.DERBY),
        //        DBNotInListCondition.of(DBDialect.DERBY),
        //        DBBetweenCondition.of(DBDialect.DERBY),
        //        DBNotBetweenCondition.of(DBDialect.DERBY),
        //        DBStartWithCondition.of(DBDialect.DERBY),
        //        DBNotStartWithCondition.of(DBDialect.DERBY),
        //        DBEndWithCondition.of(DBDialect.DERBY),
        //        DBNotEndWithCondition.of(DBDialect.DERBY))) {
        //    DBConditionManager.putCondition(DBDialect.DERBY, condition);
        //}
        DBConditionUtil.init(DBDialect.DERBY);
    }

//    public static String buildCondition(List<DerbyRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        List<DerbyRecordFilter> activeFilters = new ArrayList<>();
//        List<String> conditions = new ArrayList<>();
//        for (DerbyRecordFilter filter : filters) {
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                activeFilters.add(filter);
//                conditions.add(DerbyGeneratorUtil.quote(filter.column()) + " " + condition);
//            }
//        }
//        if (conditions.isEmpty()) {
//            return "";
//        }
//        StringBuilder builder = new StringBuilder();
//        for (int index = 0; index < conditions.size(); index++) {
//            builder.append(conditions.get(index));
//            if (index != conditions.size() - 1) {
//                builder.append(' ')
//                        .append(StringUtil.blankToDefault(activeFilters.get(index).getJoinSymbol(), "AND"))
//                        .append(' ');
//            }
//        }
//        return builder.toString();
//    }

//    public static boolean isInCondition(DBCondition condition) {
//        return condition instanceof DBInListCondition;
//    }
//
//    public static boolean isBetweenCondition(DBCondition condition) {
//        return condition instanceof DBBetweenCondition;
//    }

    /**
     * 获取generate节点
     *
     * @param column 列
     * @param condition 条件
     * @return 结果集合
     */
    public static List<Node> generateNode(DerbyColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.DERBY).getFirst() : condition;
        List<Node> nodes = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            nodes.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node first = ShellDerbyNodeUtil.generateNode(column, false);
            Node second = ShellDerbyNodeUtil.generateNode(column, false);
            first.setDisable(!condition.isRequireCondition());
            second.setDisable(!condition.isRequireCondition());
            nodes.add(first);
            nodes.add(second);
        } else {
            Node node = ShellDerbyNodeUtil.generateNode(column, false);
            node.setDisable(!condition.isRequireCondition());
            nodes.add(node);
        }
        return nodes;
    }

    /**
     * 设置节点值
     *
     * @param controls 参数
     * @param value 值
     */
    public static void setNodeVal(List<Node> controls, Object value) {
        for (int index = 0; index < controls.size(); index++) {
            if (value instanceof List<?> list) {
                ShellDerbyNodeUtil.setNodeVal(controls.get(index), list.get(index));
            } else {
                ShellDerbyNodeUtil.setNodeVal(controls.get(index), value);
            }
        }
    }

    /**
     * 获取节点值
     *
     * @param controls 参数
     * @return 获取到的节点值
     * @throws Exception 异常
     */
    public static Object getNodeVal(List<Node> controls) throws Exception {
        if (CollectionUtil.isEmpty(controls)) {
            return null;
        }
        if (controls.size() == 1) {
            return ShellDerbyNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> values = new ArrayList<>();
        for (Node control : controls) {
            values.add(ShellDerbyNodeUtil.getNodeVal(control));
        }
        return values;
    }
}
