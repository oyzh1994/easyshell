package cn.oyzh.easyshell.sqlite.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteNodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.*;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite 查询条件工具。
 *
 * @since 2026-11-03
 */
public class SQLiteConditionUtil {

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.SQLITE, SQLiteConditionUtil::init);
    }

    /**
     * 构造SQLiteConditionUtil实例
     */
    private SQLiteConditionUtil() {
    }

    /**
     * 初始化
     */
    public static void init() {
        //for (DBCondition condition : List.of(
        //        DBContainsCondition.of(DBDialect.SQLITE),
        //        DBNotContainsCondition.of(DBDialect.SQLITE),
        //        DBEqCondition.of(DBDialect.SQLITE),
        //        DBNotEqCondition.of(DBDialect.SQLITE),
        //        DBGtCondition.of(DBDialect.SQLITE),
        //        DBGtEqCondition.of(DBDialect.SQLITE),
        //        DBLtEqCondition.of(DBDialect.SQLITE),
        //        DBLtCondition.of(DBDialect.SQLITE),
        //        DBNullCondition.of(DBDialect.SQLITE),
        //        DBNotNullCondition.of(DBDialect.SQLITE),
        //        DBEmptyCondition.of(DBDialect.SQLITE),
        //        DBNotEmptyCondition.of(DBDialect.SQLITE),
        //        DBInListCondition.of(DBDialect.SQLITE),
        //        DBNotInListCondition.of(DBDialect.SQLITE),
        //        DBBetweenCondition.of(DBDialect.SQLITE),
        //        DBNotBetweenCondition.of(DBDialect.SQLITE),
        //        DBStartWithCondition.of(DBDialect.SQLITE),
        //        DBNotStartWithCondition.of(DBDialect.SQLITE),
        //        DBEndWithCondition.of(DBDialect.SQLITE),
        //        DBNotEndWithCondition.of(DBDialect.SQLITE))) {
        //    DBConditionManager.putCondition(DBDialect.SQLITE, condition);
        //}
        DBConditionUtil.init(DBDialect.SQLITE);
    }

//    public static String buildCondition(List<SQLiteRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        List<SQLiteRecordFilter> activeFilters = new ArrayList<>();
//        List<String> conditions = new ArrayList<>();
//        for (SQLiteRecordFilter filter : filters) {
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                activeFilters.add(filter);
//                conditions.add(SQLiteGeneratorUtil.quote(filter.column()) + " " + condition);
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
    public static List<Node> generateNode(SQLiteColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.SQLITE).getFirst() : condition;
        List<Node> nodes = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            nodes.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node first = ShellSqliteNodeUtil.generateNode(column, false);
            Node second = ShellSqliteNodeUtil.generateNode(column, false);
            first.setDisable(!condition.isRequireCondition());
            second.setDisable(!condition.isRequireCondition());
            nodes.add(first);
            nodes.add(second);
        } else {
            Node node = ShellSqliteNodeUtil.generateNode(column, false);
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
                ShellSqliteNodeUtil.setNodeVal(controls.get(index), list.get(index));
            } else {
                ShellSqliteNodeUtil.setNodeVal(controls.get(index), value);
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
            return ShellSqliteNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> values = new ArrayList<>();
        for (Node control : controls) {
            values.add(ShellSqliteNodeUtil.getNodeVal(control));
        }
        return values;
    }
}
