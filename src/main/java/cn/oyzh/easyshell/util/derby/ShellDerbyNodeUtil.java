package cn.oyzh.easyshell.util.derby;

import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * Derby 字段节点工具。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public final class ShellDerbyNodeUtil {

    /**
     * 构造ShellDerbyNodeUtil实例
     */
    private ShellDerbyNodeUtil() {
    }

    /**
     * 获取节点值
     *
     * @param node 节点
     * @return 获取到的节点值
     */
    public static Object getNodeVal(Node node) {
        return DBNodeUtil.getNodeVal(node);
    }

    /**
     * 设置节点值
     *
     * @param node 节点
     * @param value 值
     */
    public static void setNodeVal(Node node, Object value) {
        value = ShellDerbyDataUtil.valueStandardization(value);
        DBNodeUtil.setNodeVal(node, value);
    }

    /**
     * 获取generate节点
     *
     * @param column 列
     * @return 处理结果
     */
    public static Node generateNode(DerbyColumn column) {
        return generateNode(column, true);
    }

    /**
     * 获取generate节点
     *
     * @param column 列
     * @param handlerDefaultValue 处理器默认值值
     * @return 处理结果
     */
    public static Node generateNode(DerbyColumn column, boolean handlerDefaultValue) {
        Node node = DBNodeUtil.generateNode(column);
        if (handlerDefaultValue && column != null && column.getDefaultValue() != null) {
            DBNodeUtil.setNodeVal(node, column.getDefaultValue());
        }
        return node;
    }

//    /**
//     * 生成字段标签
//     *
//     * @param column 字段
//     * @return 标签列表
//     */
//    public static List<FXLabel> generateTags(DerbyColumn column) {
//        List<FXLabel> labels = new ArrayList<>();
//        if (column.isNullable()) {
//            FXLabel label = new FXLabel(I18nHelper.nullable());
//            label.addClass("tag_nullable");
//            labels.add(label);
//        }
//        if (column.isAutoIncrement()) {
//            FXLabel label = new FXLabel(I18nHelper.autoIncrement());
//            label.addClass("tag_autoIncrement");
//            labels.add(label);
//        }
//        if (column.isPrimaryKey()) {
//            FXLabel label = new FXLabel(I18nHelper.primaryKey());
//            label.addClass("tag_primaryKey");
//            labels.add(label);
//        }
//        if (column.isUnique()) {
//            FXLabel label = new FXLabel(I18nResourceBundle.i18nString("shell.derby.unique"));
//            label.addClass("tag_primaryKey");
//            labels.add(label);
//        }
//        if (column.isGenerated()) {
//            FXLabel label = new FXLabel(I18nResourceBundle.i18nString("shell.derby.generatedColumn"));
//            label.addClass("tag_generated");
//            labels.add(label);
//        }
//        return labels;
//    }
}
