package cn.oyzh.easyshell.polardbx.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.polardbx.object.PolardbxColumn;
import cn.oyzh.easyshell.util.polardbx.ShellPolardbxNodeUtil;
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
 * @since 2026-10-09
 */
public class PolardbxConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private PolardbxConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.POLARDBX, PolardbxConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBContainsCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNotContainsCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBEqCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNotEqCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBGtCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBGtEqCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBLtEqCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBLtCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNullCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNotNullCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBEmptyCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNotEmptyCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBInListCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNotInListCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBBetweenCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNotBetweenCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBStartWithCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNotStartWithCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBEndWithCondition.of(DBDialect.POLARDBX));
        //DBConditionManager.putCondition(DBDialect.POLARDBX, DBNotEndWithCondition.of(DBDialect.POLARDBX));
        DBConditionUtil.init(DBDialect.POLARDBX);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<PolardbxRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            PolardbxRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.POLARDBX))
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
    public static List<Node> generateNode(PolardbxColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.POLARDBX).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellPolardbxNodeUtil.generateNode(column, false);
            Node node2 = ShellPolardbxNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellPolardbxNodeUtil.generateNode(column, false);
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
                ShellPolardbxNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellPolardbxNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellPolardbxNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellPolardbxNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
