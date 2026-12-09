package cn.oyzh.easyshell.db2.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.easyshell.util.db2.ShellDb2NodeUtil;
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
 * @since 2026-11-29
 */
public class Db2ConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private Db2ConditionUtil() {
    }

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
        //DBConditionManager.putCondition(DBDialect.DB2, DBContainsCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNotContainsCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBEqCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBGtCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBLtCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNotEqCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNullCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNotNullCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBEmptyCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNotEmptyCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBLtEqCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBGtEqCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBInListCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNotInListCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBBetweenCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNotBetweenCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBStartWithCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBEndWithCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNotStartWithCondition.of(DBDialect.DB2));
        //DBConditionManager.putCondition(DBDialect.DB2, DBNotEndWithCondition.of(DBDialect.DB2));
        DBConditionUtil.init(DBDialect.DB2);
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
    public static List<Node> generateNode(Db2Column column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.DB2).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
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
        if (CollectionUtil.isEmpty(controls)) {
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
