package cn.oyzh.easyshell.h2.trees.function;

import cn.oyzh.easyshell.trees.db.value.ShellDBFunctionsTreeItemValue;
import cn.oyzh.fx.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;

/**
 * H2 例程分组节点值
 * <p>
 * H2 函数与过程共用同一分组类型，名称与图标按分组类型区分。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellH2RoutinesTreeItemValue extends ShellDBFunctionsTreeItemValue {

    /**
     * 构造 H2 例程分组节点值
     *
     * @param item 例程分组节点
     */
    public ShellH2RoutinesTreeItemValue(ShellH2RoutinesTreeItem item) {
        super(item);
    }

    @Override
    public ShellH2RoutinesTreeItem item() {
        return (ShellH2RoutinesTreeItem) super.item();
    }

    @Override
    public String name() {
        return this.item().kind() == H2RoutineKind.FUNCTION
                ? I18nHelper.function() : I18nHelper.procedure();
    }

    @Override
    public SVGGlyph graphic() {
        if (super.graphic() == null) {
            super.graphic(this.item().kind() == H2RoutineKind.FUNCTION
                    ? new FunctionSVGGlyph() : new ProcedureSVGGlyph());
            super.graphic().disableTheme();
        }
        return super.graphic();
    }
}
