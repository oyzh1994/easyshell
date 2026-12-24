package cn.oyzh.easyshell.tdsql.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.tdsql.object.TdsqlColumn;
import cn.oyzh.easyshell.util.tdsql.ShellTdsqlNodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.*;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * 条件工具类
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class TdsqlConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private TdsqlConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.TDSQL, TdsqlConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBContainsCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNotContainsCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBEqCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNotEqCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBGtCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBGtEqCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBLtEqCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBLtCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNullCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNotNullCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBEmptyCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNotEmptyCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBInListCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNotInListCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBBetweenCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNotBetweenCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBStartWithCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNotStartWithCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBEndWithCondition.of(DBDialect.TDSQL));
        //DBConditionManager.putCondition(DBDialect.TDSQL, DBNotEndWithCondition.of(DBDialect.TDSQL));
        DBConditionUtil.init(DBDialect.TDSQL);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<TdsqlRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            TdsqlRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.TDSQL))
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
    public static List<Node> generateNode(TdsqlColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.TDSQL).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellTdsqlNodeUtil.generateNode(column, false);
            Node node2 = ShellTdsqlNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellTdsqlNodeUtil.generateNode(column, false);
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
                ShellTdsqlNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellTdsqlNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellTdsqlNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellTdsqlNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
