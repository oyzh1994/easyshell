package cn.oyzh.easyshell.firebird.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.firebird.object.FirebirdColumn;
import cn.oyzh.easyshell.util.firebird.ShellFirebirdNodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBConditionManager;
import cn.oyzh.fx.db.condition.DBConditionUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * 条件工具类
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private FirebirdConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.FIREBIRD, FirebirdConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBContainsCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNotContainsCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBEqCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBGtCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBLtCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNotEqCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNullCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNotNullCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBEmptyCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNotEmptyCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBLtEqCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBGtEqCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBInListCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNotInListCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBBetweenCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNotBetweenCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBStartWithCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNotStartWithCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBEndWithCondition.of(DBDialect.FIREBIRD));
        //DBConditionManager.putCondition(DBDialect.FIREBIRD, DBNotEndWithCondition.of(DBDialect.FIREBIRD));
        DBConditionUtil.init(DBDialect.FIREBIRD);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<FirebirdRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            FirebirdRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.FIREBIRD))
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
    public static List<Node> generateNode(FirebirdColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.FIREBIRD).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellFirebirdNodeUtil.generateNode(column, false);
            Node node2 = ShellFirebirdNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellFirebirdNodeUtil.generateNode(column, false);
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
                ShellFirebirdNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellFirebirdNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellFirebirdNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellFirebirdNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
