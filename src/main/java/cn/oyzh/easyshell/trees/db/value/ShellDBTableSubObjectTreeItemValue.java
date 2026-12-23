package cn.oyzh.easyshell.trees.db.value;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubKind;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubObjectTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.plus.gui.svg.glyph.database.CheckSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ColumnSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ForeignkeySVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.IndexSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.KeySVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TriggerSVGGlyph;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemValue;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.paint.Color;

import java.util.List;

/**
 * 表节点子对象叶子节点值
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellDBTableSubObjectTreeItemValue extends RichTreeItemValue {

    /**
     * 非空标记颜色
     */
    private static final Color NOT_NULL_COLOR = Color.web("#E6A23C");

    /**
     * 可空标记颜色
     */
    private static final Color NULLABLE_COLOR = Color.DARKGRAY;

    /**
     * 构造表节点子对象叶子节点值
     *
     * @param item 子对象节点
     */
    public ShellDBTableSubObjectTreeItemValue(ShellDBTableSubObjectTreeItem item) {
        super(item);
        this.setRichMode(true);
    }

    @Override
    public ShellDBTableSubObjectTreeItem item() {
        return (ShellDBTableSubObjectTreeItem) super.item();
    }

    @Override
    public String name() {
        return switch (this.item().kind()) {
            case FIELD -> this.fieldName();
            case FOREIGN_KEY -> this.foreignKeyName();
            default -> this.item().itemName();
        };
    }

    /**
     * 生成字段展示文本：字段名 (类型)
     *
     * @return 展示文本
     */
    private String fieldName() {
        String name = this.item().itemName();
        if (this.item().value() instanceof DBColumn column && StringUtil.isNotBlank(column.getType())) {
            return name + " (" + column.getType() + ")";
        }
        return name;
    }

    /**
     * 生成外键展示文本：字段 → 引用表.引用字段
     *
     * @return 展示文本
     */
    private String foreignKeyName() {
        if (this.item().value() instanceof DBForeignKey foreignKey) {
            String columns = this.join(foreignKey.getColumns());
            String referencedTable = foreignKey.getReferencedTable();
            String referencedColumns = this.join(foreignKey.getReferencedColumns());
            String referenced = StringUtil.blankToDefault(referencedTable, "");
            if (StringUtil.isNotBlank(referencedColumns)) {
                referenced = StringUtil.isBlank(referenced) ? referencedColumns : referenced + "." + referencedColumns;
            }
            if (StringUtil.isNotBlank(columns) && StringUtil.isNotBlank(referenced)) {
                return columns + " → " + referenced;
            }
            if (StringUtil.isNotBlank(referenced)) {
                return referenced;
            }
        }
        return this.item().itemName();
    }

    /**
     * 拼接名称列表
     *
     * @param values 名称列表
     * @return 拼接结果
     */
    private String join(List<String> values) {
        return values == null ? "" : String.join(", ", values);
    }

    @Override
    public String extra() {
        if (this.item().kind() == ShellDBTableSubKind.FIELD
                && this.item().value() instanceof DBColumn column) {
            return column.isNullable() ? I18nHelper.nullable() : ShellI18nHelper.notNull();
        }
        return super.extra();
    }

    @Override
    public Color extraColor() {
        if (this.item().kind() == ShellDBTableSubKind.FIELD
                && this.item().value() instanceof DBColumn column) {
            return column.isNullable() ? NULLABLE_COLOR : NOT_NULL_COLOR;
        }
        return super.extraColor();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            SVGGlyph glyph = switch (this.item().kind()) {
                case FIELD -> this.item().value() instanceof DBColumn column && column.isPrimaryKey()
                        ? new KeySVGGlyph() : new ColumnSVGGlyph();
                case INDEX -> new IndexSVGGlyph();
                case FOREIGN_KEY -> new ForeignkeySVGGlyph();
                case TRIGGER -> new TriggerSVGGlyph();
                case CHECK -> new CheckSVGGlyph();
            };
            glyph.disableTheme();
            super.graphic(glyph);
        }
        return super.graphic();
    }
}
