package cn.oyzh.easyshell.util.access;

import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.util.DBNodeUtil;
import javafx.scene.Node;

/**
 * Microsoft Access 字段节点工具。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public final class ShellAccessNodeUtil {

    /**
     * 构造ShellAccessNodeUtil实例
     */
    private ShellAccessNodeUtil() {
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
        DBNodeUtil.setNodeVal(node, ShellAccessDataUtil.valueStandardization(value));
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
