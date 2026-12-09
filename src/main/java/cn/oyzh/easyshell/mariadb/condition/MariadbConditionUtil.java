package cn.oyzh.easyshell.mariadb.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mariadb.object.MariadbColumn;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbNodeUtil;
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
 * @since 2026-10-09
 */
public class MariadbConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private MariadbConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.MARIADB, MariadbConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBContainsCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNotContainsCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBEqCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNotEqCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBGtCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBGtEqCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBLtEqCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBLtCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNullCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNotNullCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBEmptyCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNotEmptyCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBInListCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNotInListCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBBetweenCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNotBetweenCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBStartWithCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNotStartWithCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBEndWithCondition.of(DBDialect.MARIADB));
        //DBConditionManager.putCondition(DBDialect.MARIADB, DBNotEndWithCondition.of(DBDialect.MARIADB));
        DBConditionUtil.init(DBDialect.MARIADB);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<MariadbRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            MariadbRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.MARIADB))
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
    public static List<Node> generateNode(MariadbColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.MARIADB).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellMariadbNodeUtil.generateNode(column, false);
            Node node2 = ShellMariadbNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellMariadbNodeUtil.generateNode(column, false);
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
                ShellMariadbNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellMariadbNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellMariadbNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellMariadbNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
