package cn.oyzh.easyshell.dolt.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dolt.object.DoltColumn;
import cn.oyzh.easyshell.util.dolt.ShellDoltNodeUtil;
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
public class DoltConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private DoltConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.DOLT, DoltConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.DOLT, DBContainsCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNotContainsCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBEqCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNotEqCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBGtCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBGtEqCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBLtEqCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBLtCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNullCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNotNullCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBEmptyCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNotEmptyCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBInListCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNotInListCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBBetweenCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNotBetweenCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBStartWithCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNotStartWithCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBEndWithCondition.of(DBDialect.DOLT));
        //DBConditionManager.putCondition(DBDialect.DOLT, DBNotEndWithCondition.of(DBDialect.DOLT));
        DBConditionUtil.init(DBDialect.DOLT);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<DoltRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            DoltRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.DOLT))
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
    public static List<Node> generateNode(DoltColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.DOLT).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellDoltNodeUtil.generateNode(column, false);
            Node node2 = ShellDoltNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellDoltNodeUtil.generateNode(column, false);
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
                ShellDoltNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellDoltNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellDoltNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellDoltNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
