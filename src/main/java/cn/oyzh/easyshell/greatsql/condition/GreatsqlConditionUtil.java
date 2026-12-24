package cn.oyzh.easyshell.greatsql.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlNodeUtil;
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
public class GreatsqlConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private GreatsqlConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.GREATSQL, GreatsqlConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBContainsCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNotContainsCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBEqCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNotEqCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBGtCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBGtEqCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBLtEqCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBLtCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNullCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNotNullCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBEmptyCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNotEmptyCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBInListCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNotInListCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBBetweenCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNotBetweenCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBStartWithCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNotStartWithCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBEndWithCondition.of(DBDialect.GREATSQL));
        //DBConditionManager.putCondition(DBDialect.GREATSQL, DBNotEndWithCondition.of(DBDialect.GREATSQL));
        DBConditionUtil.init(DBDialect.GREATSQL);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<GreatsqlRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            GreatsqlRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.GREATSQL))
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
    public static List<Node> generateNode(GreatsqlColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.GREATSQL).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellGreatsqlNodeUtil.generateNode(column, false);
            Node node2 = ShellGreatsqlNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellGreatsqlNodeUtil.generateNode(column, false);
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
                ShellGreatsqlNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellGreatsqlNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellGreatsqlNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellGreatsqlNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
