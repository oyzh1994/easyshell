package cn.oyzh.easyshell.dameng.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.column.DamengColumn;
import cn.oyzh.easyshell.util.dameng.ShellDamengNodeUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBBetweenCondition;
import cn.oyzh.fx.db.condition.DBConditionUtil;
import cn.oyzh.fx.db.condition.DBContainsCondition;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBConditionManager;
import cn.oyzh.fx.db.condition.DBEmptyCondition;
import cn.oyzh.fx.db.condition.DBEndWithCondition;
import cn.oyzh.fx.db.condition.DBEqCondition;
import cn.oyzh.fx.db.condition.DBGtCondition;
import cn.oyzh.fx.db.condition.DBGtEqCondition;
import cn.oyzh.fx.db.condition.DBInListCondition;
import cn.oyzh.fx.db.condition.DBLtCondition;
import cn.oyzh.fx.db.condition.DBLtEqCondition;
import cn.oyzh.fx.db.condition.DBNotBetweenCondition;
import cn.oyzh.fx.db.condition.DBNotContainsCondition;
import cn.oyzh.fx.db.condition.DBNotEmptyCondition;
import cn.oyzh.fx.db.condition.DBNotEndWithCondition;
import cn.oyzh.fx.db.condition.DBNotEqCondition;
import cn.oyzh.fx.db.condition.DBNotInListCondition;
import cn.oyzh.fx.db.condition.DBNotNullCondition;
import cn.oyzh.fx.db.condition.DBNotStartWithCondition;
import cn.oyzh.fx.db.condition.DBNullCondition;
import cn.oyzh.fx.db.condition.DBStartWithCondition;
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
public class DamengConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private DamengConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.DAMENG, DamengConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        DBConditionManager.putCondition(DBDialect.DAMENG, DBContainsCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNotContainsCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBEqCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBGtCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBLtCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNotEqCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNullCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNotNullCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBEmptyCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNotEmptyCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBLtEqCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBGtEqCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBInListCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNotInListCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBBetweenCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNotBetweenCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBStartWithCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBEndWithCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNotStartWithCondition.of(DBDialect.DAMENG));
        DBConditionManager.putCondition(DBDialect.DAMENG, DBNotEndWithCondition.of(DBDialect.DAMENG));
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<DamengRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            DamengRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.DAMENG))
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
    public static List<Node> generateNode(DamengColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.DAMENG).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellDamengNodeUtil.generateNode(column, false);
            Node node2 = ShellDamengNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellDamengNodeUtil.generateNode(column, false);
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
                ShellDamengNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellDamengNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellDamengNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellDamengNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
