package cn.oyzh.easyshell.opengauss.condition;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussNodeUtil;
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
 * @since 2026-12-24
 */
public class OpenGaussConditionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private OpenGaussConditionUtil() {
    }

    static {
        ensureRegistered();
    }

    /**
     * 确保条件初始化器已注册
     */
    public static void ensureRegistered() {
        DBConditionManager.registerInitializer(DBDialect.OPENGAUSS, OpenGaussConditionUtil::init);
    }

    /**
     * 初始化
     */
    public static void init() {
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBContainsCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNotContainsCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBEqCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBGtCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBLtCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNotEqCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNullCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNotNullCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBEmptyCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNotEmptyCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBLtEqCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBGtEqCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBInListCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNotInListCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBBetweenCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNotBetweenCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBStartWithCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNotStartWithCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBEndWithCondition.of(DBDialect.OPENGAUSS));
        //DBConditionManager.putCondition(DBDialect.OPENGAUSS, DBNotEndWithCondition.of(DBDialect.OPENGAUSS));
        DBConditionUtil.init(DBDialect.OPENGAUSS);
    }

//    /**
//     * 构建条件
//     *
//     * @param filters 过滤条件
//     * @return 条件
//     * @throws Exception 异常
//     */
//    public static String buildCondition(List<OpenGaussRecordFilter> filters) throws Exception {
//        if (filters == null || filters.isEmpty()) {
//            return "";
//        }
//        StringBuilder conditions = new StringBuilder();
//        for (int i = 0; i < filters.size(); i++) {
//            OpenGaussRecordFilter filter = filters.get(i);
//            String condition = filter.condition();
//            if (StringUtil.isNotBlank(condition)) {
//                conditions.append(DBUtil.wrap(filter.column(), DBDialect.OPENGAUSS))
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
    public static List<Node> generateNode(OpenGaussColumn column, DBCondition condition) {
        condition = condition == null ? DBConditionManager.conditions(DBDialect.OPENGAUSS).getFirst() : condition;
        List<Node> list = new ArrayList<>();
        if (DBConditionUtil.isInCondition(condition)) {
            ClearableTextField node = new ClearableTextField();
            node.setDisable(!condition.isRequireCondition());
            list.add(node);
        } else if (DBConditionUtil.isBetweenCondition(condition)) {
            Node node1 = ShellOpenGaussNodeUtil.generateNode(column, false);
            Node node2 = ShellOpenGaussNodeUtil.generateNode(column, false);
            node1.setDisable(!condition.isRequireCondition());
            node2.setDisable(!condition.isRequireCondition());
            list.add(node1);
            list.add(node2);
        } else {
            Node node = ShellOpenGaussNodeUtil.generateNode(column, false);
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
                ShellOpenGaussNodeUtil.setNodeVal(controls.get(i), list.get(i));
            } else {
                ShellOpenGaussNodeUtil.setNodeVal(controls.get(i), value);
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
            return ShellOpenGaussNodeUtil.getNodeVal(controls.getFirst());
        }
        List<Object> list = new ArrayList<>();
        for (Node control : controls) {
            list.add(ShellOpenGaussNodeUtil.getNodeVal(control));
        }
        return list;
    }
}
