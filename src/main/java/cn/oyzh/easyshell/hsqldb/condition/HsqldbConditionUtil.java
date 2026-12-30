package cn.oyzh.easyshell.hsqldb.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbNodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBConditionManager;
import cn.oyzh.fx.db.condition.DBConditionUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * Hsqldb 查询条件工具。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class HsqldbConditionUtil {

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.HSQLDB, HsqldbConditionUtil::init);
    }

    /**
     * 构造HsqldbConditionUtil实例
     */
    private HsqldbConditionUtil() {
    }

    /**
     * 初始化
     */
    public static void init() {
        //for (DBCondition condition : List.of(
        //        DBContainsCondition.of(DBDialect.HSQLDB),
        //        DBNotContainsCondition.of(DBDialect.HSQLDB),
        //        DBEqCondition.of(DBDialect.HSQLDB),
        //        DBNotEqCondition.of(DBDialect.HSQLDB),
        //        DBGtCondition.of(DBDialect.HSQLDB),
        //        DBGtEqCondition.of(DBDialect.HSQLDB),
        //        DBLtEqCondition.of(DBDialect.HSQLDB),
        //        DBLtCondition.of(DBDialect.HSQLDB),
        //        DBNullCondition.of(DBDialect.HSQLDB),
        //        DBNotNullCondition.of(DBDialect.HSQLDB),
        //        DBEmptyCondition.of(DBDialect.HSQLDB),
        //        DBNotEmptyCondition.of(DBDialect.HSQLDB),
        //        DBInListCondition.of(DBDialect.HSQLDB),
        //        DBNotInListCondition.of(DBDialect.HSQLDB),
        //        DBBetweenCondition.of(DBDialect.HSQLDB),
        //        DBNotBetweenCondition.of(DBDialect.HSQLDB),
        //        DBStartWithCondition.of(DBDialect.HSQLDB),
        //        DBNotStartWithCondition.of(DBDialect.HSQLDB),
        //        DBEndWithCondition.of(DBDialect.HSQLDB),
        //        DBNotEndWithCondition.of(DBDialect.HSQLDB))) {
        //    DBConditionManager.putCondition(DBDialect.HSQLDB, condition);
        //}
        DBConditionUtil.init(DBDialect.HSQLDB);
    }

//    public static String buildCondition(List<HsqldbRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        List<HsqldbRecordFilter> activeFilters = new ArrayList<>();
//        List<String> conditions = new ArrayList<>();
//        for (HsqldbRecordFilter filter : filters) {
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                activeFilters.add(filter);
//                conditions.add(HsqldbGeneratorUtil.quote(filter.column()) + " " + condition);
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
    public static List<Node> generateNode(HsqldbColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.HSQLDB).getFirst() : condition;
        List<Node> nodes = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            nodes.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node first = ShellHsqldbNodeUtil.generateNode(column, false);
            Node second = ShellHsqldbNodeUtil.generateNode(column, false);
            first.setDisable(!condition.isRequireCondition());
            second.setDisable(!condition.isRequireCondition());
            nodes.add(first);
            nodes.add(second);
        } else {
            Node node = ShellHsqldbNodeUtil.generateNode(column, false);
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
                ShellHsqldbNodeUtil.setNodeVal(controls.get(index), list.get(index));
            } else {
                ShellHsqldbNodeUtil.setNodeVal(controls.get(index), value);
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
            return ShellHsqldbNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> values = new ArrayList<>();
        for (Node control : controls) {
            values.add(ShellHsqldbNodeUtil.getNodeVal(control));
        }
        return values;
    }
}
