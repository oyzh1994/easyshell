package cn.oyzh.easyshell.h2.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.util.h2.ShellH2NodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBConditionManager;
import cn.oyzh.fx.db.condition.DBConditionUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * H2 查询条件工具。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class H2ConditionUtil {

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.H2, H2ConditionUtil::init);
    }

    /**
     * 构造H2ConditionUtil实例
     */
    private H2ConditionUtil() {
    }

    /**
     * 初始化
     */
    public static void init() {
        //for (DBCondition condition : List.of(
        //        DBContainsCondition.of(DBDialect.H2),
        //        DBNotContainsCondition.of(DBDialect.H2),
        //        DBEqCondition.of(DBDialect.H2),
        //        DBNotEqCondition.of(DBDialect.H2),
        //        DBGtCondition.of(DBDialect.H2),
        //        DBGtEqCondition.of(DBDialect.H2),
        //        DBLtEqCondition.of(DBDialect.H2),
        //        DBLtCondition.of(DBDialect.H2),
        //        DBNullCondition.of(DBDialect.H2),
        //        DBNotNullCondition.of(DBDialect.H2),
        //        DBEmptyCondition.of(DBDialect.H2),
        //        DBNotEmptyCondition.of(DBDialect.H2),
        //        DBInListCondition.of(DBDialect.H2),
        //        DBNotInListCondition.of(DBDialect.H2),
        //        DBBetweenCondition.of(DBDialect.H2),
        //        DBNotBetweenCondition.of(DBDialect.H2),
        //        DBStartWithCondition.of(DBDialect.H2),
        //        DBNotStartWithCondition.of(DBDialect.H2),
        //        DBEndWithCondition.of(DBDialect.H2),
        //        DBNotEndWithCondition.of(DBDialect.H2))) {
        //    DBConditionManager.putCondition(DBDialect.H2, condition);
        //}
        DBConditionUtil.init(DBDialect.H2);
    }

//    public static String buildCondition(List<H2RecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        List<H2RecordFilter> activeFilters = new ArrayList<>();
//        List<String> conditions = new ArrayList<>();
//        for (H2RecordFilter filter : filters) {
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                activeFilters.add(filter);
//                conditions.add(H2GeneratorUtil.quote(filter.column()) + " " + condition);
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
    public static List<Node> generateNode(H2Column column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.H2).getFirst() : condition;
        List<Node> nodes = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            nodes.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node first = ShellH2NodeUtil.generateNode(column, false);
            Node second = ShellH2NodeUtil.generateNode(column, false);
            first.setDisable(!condition.isRequireCondition());
            second.setDisable(!condition.isRequireCondition());
            nodes.add(first);
            nodes.add(second);
        } else {
            Node node = ShellH2NodeUtil.generateNode(column, false);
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
                ShellH2NodeUtil.setNodeVal(controls.get(index), list.get(index));
            } else {
                ShellH2NodeUtil.setNodeVal(controls.get(index), value);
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
            return ShellH2NodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> values = new ArrayList<>();
        for (Node control : controls) {
            values.add(ShellH2NodeUtil.getNodeVal(control));
        }
        return values;
    }
}
