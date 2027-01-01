package cn.oyzh.easyshell.cockroachdb.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBNodeUtil;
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
 * @since 2027-01-01
 */
public class CockroachDBConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private CockroachDBConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.COCKROACHDB, CockroachDBConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBContainsCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNotContainsCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBEqCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBGtCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBLtCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNotEqCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNullCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNotNullCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBEmptyCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNotEmptyCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBLtEqCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBGtEqCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBInListCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNotInListCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBBetweenCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNotBetweenCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBStartWithCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNotStartWithCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBEndWithCondition.of(DBDialect.COCKROACHDB));
        //DBConditionManager.putCondition(DBDialect.COCKROACHDB, DBNotEndWithCondition.of(DBDialect.COCKROACHDB));
        DBConditionUtil.init(DBDialect.COCKROACHDB);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<CockroachDBRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            CockroachDBRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.COCKROACHDB))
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
    public static List<Node> generateNode(CockroachDBColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.COCKROACHDB).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.disable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellCockroachDBNodeUtil.generateNode(column, false);
            Node node2 = ShellCockroachDBNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellCockroachDBNodeUtil.generateNode(column, false);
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
                ShellCockroachDBNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellCockroachDBNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellCockroachDBNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellCockroachDBNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
