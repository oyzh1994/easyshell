package cn.oyzh.easyshell.util.trino;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.util.DBNodeUtil;
import javafx.scene.Node;

/**
 * Trino 字段节点工具。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellTrinoNodeUtil {

    /**
     * 构造ShellTrinoNodeUtil实例
     */
    private ShellTrinoNodeUtil() {
    }

    /**
     * 获取节点值
     *
     * @param node 节点
     * @return 节点值
     */
    public static Object getNodeVal(Node node) {
        return DBNodeUtil.getNodeVal(node);
    }

    /**
     * 设置节点值
     *
     * @param node  节点
     * @param value 值
     */
    public static void setNodeVal(Node node, Object value) {
        DBNodeUtil.setNodeVal(node, ShellTrinoDataUtil.valueStandardization(value));
    }

    /**
     * 生成节点
     *
     * @param column               列
     * @param handlerDefaultValue  是否填充默认值
     * @return 节点
     */
    public static Node generateNode(DBColumn column, boolean handlerDefaultValue) {
        Node node = DBNodeUtil.generateNode(column);
        if (handlerDefaultValue && column != null && column.getDefaultValue() != null) {
            DBNodeUtil.setNodeVal(node, column.getDefaultValue());
        }
        return node;
    }
}
