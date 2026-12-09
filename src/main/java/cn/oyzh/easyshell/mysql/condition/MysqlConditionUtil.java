package cn.oyzh.easyshell.mysql.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
import cn.oyzh.easyshell.util.mysql.ShellMysqlNodeUtil;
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
 * @since 2025-11-06
 */
public class MysqlConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private MysqlConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.MYSQL, MysqlConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBContainsCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNotContainsCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBEqCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNotEqCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBGtCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBGtEqCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBLtEqCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBLtCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNullCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNotNullCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBEmptyCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNotEmptyCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBInListCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNotInListCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBBetweenCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNotBetweenCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBStartWithCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNotStartWithCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBEndWithCondition.of(DBDialect.MYSQL));
        //DBConditionManager.putCondition(DBDialect.MYSQL, DBNotEndWithCondition.of(DBDialect.MYSQL));
        DBConditionUtil.init(DBDialect.MYSQL);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<MysqlRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            MysqlRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.MYSQL))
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
    public static List<Node> generateNode(MysqlColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.MYSQL).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellMysqlNodeUtil.generateNode(column, false);
            Node node2 = ShellMysqlNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellMysqlNodeUtil.generateNode(column, false);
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
                ShellMysqlNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellMysqlNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellMysqlNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellMysqlNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
