package cn.oyzh.easyshell.tabs.db.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * 统一数据库记录标签页。
 * <p>
 * 表记录和视图记录共用本页，Mongo 文档页继续使用原有页面。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBRecordTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/record/shellDBRecordTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = this.target() != null && this.target().view() ? new ViewSVGGlyph() : new TableSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        ShellRecordTarget target = this.target();
        if (target == null) {
            return;
        }
        this.text(target.objectName() + "@" + target.scope() + "(" + target.connectName() + ")");
    }

    /**
     * 初始化
     *
     * @param target 记录页目标
     */
    public void init(ShellRecordTarget target) {
        this.controller().init(target);
        this.flush();
    }

    @Override
    public ShellDBRecordTabController controller() {
        return (ShellDBRecordTabController) super.controller();
    }

    /**
     * 获取记录页目标
     *
     * @return 目标
     */
    public ShellRecordTarget target() {
        return this.controller() == null ? null : this.controller().getTarget();
    }

    /**
     * 获取目标来源对象
     *
     * @return 来源对象
     */
    public Object source() {
        ShellRecordTarget target = this.target();
        return target == null ? null : target.source();
    }

    /**
     * 获取对象名称
     *
     * @return 对象名称
     */
    public String objectName() {
        ShellRecordTarget target = this.target();
        return target == null ? null : target.objectName();
    }

    /**
     * 是否为视图记录页
     *
     * @return 是视图返回 true
     */
    public boolean view() {
        ShellRecordTarget target = this.target();
        return target != null && target.view();
    }

    @Override
    public void reload() {
        this.controller().reload();
    }

    /**
     * 对象重命名后原地刷新记录页。
     * <p>
     * 不关闭当前页签，改为更新目标名称、标题与变更监听键后重新加载数据，
     * 避免树选中项与页签内容错位。
     *
     * @param newName 新对象名称
     */
    public void reloadRenamed(String newName) {
        this.controller().reloadRenamed(newName);
    }

    @Override
    protected void onTabCloseRequest(Event event) {
        this.closeTab();
    }
}
