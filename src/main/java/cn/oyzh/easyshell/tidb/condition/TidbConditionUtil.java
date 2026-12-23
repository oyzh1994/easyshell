package cn.oyzh.easyshell.tidb.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.tidb.object.TidbColumn;
import cn.oyzh.easyshell.util.tidb.ShellTidbNodeUtil;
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
public class TidbConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private TidbConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.TIDB, TidbConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.TIDB, DBContainsCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNotContainsCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBEqCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNotEqCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBGtCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBGtEqCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBLtEqCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBLtCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNullCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNotNullCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBEmptyCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNotEmptyCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBInListCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNotInListCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBBetweenCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNotBetweenCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBStartWithCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNotStartWithCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBEndWithCondition.of(DBDialect.TIDB));
        //DBConditionManager.putCondition(DBDialect.TIDB, DBNotEndWithCondition.of(DBDialect.TIDB));
        DBConditionUtil.init(DBDialect.TIDB);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<TidbRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            TidbRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.TIDB))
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
    public static List<Node> generateNode(TidbColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.TIDB).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellTidbNodeUtil.generateNode(column, false);
            Node node2 = ShellTidbNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellTidbNodeUtil.generateNode(column, false);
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
                ShellTidbNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellTidbNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellTidbNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellTidbNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
