package cn.oyzh.easyshell.tabs.db.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ViewSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * 视图设计标签页
 * <p>
 * 各数据库共用此标签页，视图的 DBClient 操作与 SQL 预览由 {@link ShellViewTarget} 提供，
 * 方言特有高级特性由公共控制器动态加载。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellDBViewDesignTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/view/shellDBViewDesignTab.fxml";
    }

    @Override
    public void flushGraphic() {
        ViewSVGGlyph graphic = (ViewSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new ViewSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        String name = this.viewName();
        if (StringUtil.isBlank(name)) {
            name = I18nHelper.unnamedView();
        }
        if (this.isUnsaved()) {
            this.text("* " + name + "@" + this.scope() + "(" + this.connectName() + ")");
        } else {
            this.text(name + "@" + this.scope() + "(" + this.connectName() + ")");
        }
    }

    /**
     * 获取视图对象
     *
     * @return 视图对象
     */
    public DBView view() {
        return this.controller().getView();
    }

    /**
     * 获取视图名称
     *
     * @return 视图名称
     */
    public String viewName() {
        DBView view = this.view();
        return view == null ? null : view.getName();
    }

    /**
     * 获取视图所属范围
     *
     * @return 范围名称
     */
    public String scope() {
        ShellViewTarget<?> target = this.target();
        if (target == null) {
            return null;
        }
        return StringUtil.isBlank(target.schema()) ? target.dbName() : target.schema();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        ShellViewTarget<?> target = this.target();
        return target == null ? null : target.connectName();
    }

    /**
     * 获取视图设计目标
     *
     * @return 设计目标
     */
    public ShellViewTarget<?> target() {
        return this.controller().getTarget();
    }

    /**
     * 初始化
     *
     * @param view   视图对象
     * @param target 视图设计目标
     */
    public void init(DBView view, ShellViewTarget<?> target) {
        this.controller().init(view, target);
        this.flush();
    }

    /**
     * 重命名后原地刷新当前设计页（不关闭 tab），保持位置与选中态。
     *
     * @param newName 重命名后的新名称
     */
    public void reloadRenamed(String newName) {
        this.controller().reloadRenamed(newName);
        // 刷新标题为新名称
        this.flush();
    }

    @Override
    public ShellDBViewDesignTabController controller() {
        return (ShellDBViewDesignTabController) super.controller();
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return this.controller().isUnsaved();
    }

    @Override
    protected void onTabCloseRequest(Event event) {
        if (this.isUnsaved() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            event.consume();
        } else {
            this.closeTab();
        }
    }
}
