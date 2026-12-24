package cn.oyzh.easyshell.oceanbase.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseNodeUtil;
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
public class OceanbaseConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private OceanbaseConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.OCEANBASE, OceanbaseConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBContainsCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNotContainsCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBEqCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNotEqCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBGtCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBGtEqCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBLtEqCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBLtCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNullCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNotNullCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBEmptyCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNotEmptyCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBInListCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNotInListCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBBetweenCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNotBetweenCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBStartWithCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNotStartWithCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBEndWithCondition.of(DBDialect.OCEANBASE));
        //DBConditionManager.putCondition(DBDialect.OCEANBASE, DBNotEndWithCondition.of(DBDialect.OCEANBASE));
        DBConditionUtil.init(DBDialect.OCEANBASE);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<OceanbaseRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            OceanbaseRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.OCEANBASE))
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
    public static List<Node> generateNode(OceanbaseColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.OCEANBASE).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellOceanbaseNodeUtil.generateNode(column, false);
            Node node2 = ShellOceanbaseNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellOceanbaseNodeUtil.generateNode(column, false);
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
                ShellOceanbaseNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellOceanbaseNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellOceanbaseNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellOceanbaseNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
