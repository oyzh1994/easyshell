package cn.oyzh.easyshell.oracle.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.easyshell.util.oracle.ShellOracleNodeUtil;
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
 * @since 2026-09-02
 */
public class OracleConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private OracleConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.ORACLE, OracleConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBContainsCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNotContainsCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBEqCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBGtCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBLtCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNotEqCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNullCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNotNullCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBEmptyCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNotEmptyCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBLtEqCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBGtEqCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBInListCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNotInListCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBBetweenCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNotBetweenCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBStartWithCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBEndWithCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNotStartWithCondition.of(DBDialect.ORACLE));
        //DBConditionManager.putCondition(DBDialect.ORACLE, DBNotEndWithCondition.of(DBDialect.ORACLE));
        DBConditionUtil.init(DBDialect.ORACLE);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<OracleRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            OracleRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.ORACLE))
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
    public static List<Node> generateNode(OracleColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.ORACLE).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellOracleNodeUtil.generateNode(column, false);
            Node node2 = ShellOracleNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellOracleNodeUtil.generateNode(column, false);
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
                ShellOracleNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellOracleNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellOracleNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellOracleNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
