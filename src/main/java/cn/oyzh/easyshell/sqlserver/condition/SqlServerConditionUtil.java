package cn.oyzh.easyshell.sqlserver.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerNodeUtil;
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
 * @since 2026-11-22
 */
public class SqlServerConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private SqlServerConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.SQLSERVER, SqlServerConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBContainsCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNotContainsCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBEqCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBGtCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBLtCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNotEqCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNullCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNotNullCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBEmptyCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNotEmptyCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBLtEqCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBGtEqCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBInListCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNotInListCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBBetweenCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNotBetweenCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBStartWithCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNotStartWithCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBEndWithCondition.of(DBDialect.SQLSERVER));
        //DBConditionManager.putCondition(DBDialect.SQLSERVER, DBNotEndWithCondition.of(DBDialect.SQLSERVER));
        DBConditionUtil.init(DBDialect.SQLSERVER);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<SqlServerRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            SqlServerRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.SQLSERVER))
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
    public static List<Node> generateNode(SqlServerColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.SQLSERVER).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellSqlServerNodeUtil.generateNode(column, false);
            Node node2 = ShellSqlServerNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellSqlServerNodeUtil.generateNode(column, false);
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
                ShellSqlServerNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellSqlServerNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellSqlServerNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellSqlServerNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
