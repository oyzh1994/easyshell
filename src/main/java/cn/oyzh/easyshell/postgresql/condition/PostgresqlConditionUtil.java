package cn.oyzh.easyshell.postgresql.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlNodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.*;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * 条件工具类
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class PostgresqlConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private PostgresqlConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.POSTGRESQL, PostgresqlConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBContainsCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNotContainsCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBEqCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBGtCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBLtCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNotEqCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNullCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNotNullCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBEmptyCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNotEmptyCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBLtEqCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBGtEqCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBInListCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNotInListCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBBetweenCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNotBetweenCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBStartWithCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNotStartWithCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBEndWithCondition.of(DBDialect.POSTGRESQL));
        //DBConditionManager.putCondition(DBDialect.POSTGRESQL, DBNotEndWithCondition.of(DBDialect.POSTGRESQL));
        DBConditionUtil.init(DBDialect.POSTGRESQL);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<PostgresqlRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            PostgresqlRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.POSTGRESQL))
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

//    /**
//     * 是否in条件
//     *
//     * @param condition 条件
//     * @return 结果
//     */
//    public static boolean isInCondition(DBCondition condition) {
//        return condition instanceof DBInListCondition;
//    }
//
//    /**
//     * 是否介于条件
//     *
//     * @param condition 条件
//     * @return 结果
//     */
//    public static boolean isBetweenCondition(DBCondition condition) {
//        return condition instanceof DBBetweenCondition;
//    }

    /**
     * 生成节点
     *
     * @param column    字段
     * @param condition 条件
     * @return 节点
     */
    public static List<Node> generateNode(PostgresqlColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.POSTGRESQL).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellPostgresqlNodeUtil.generateNode(column, false);
            Node node2 = ShellPostgresqlNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellPostgresqlNodeUtil.generateNode(column, false);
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
                ShellPostgresqlNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellPostgresqlNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellPostgresqlNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellPostgresqlNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
