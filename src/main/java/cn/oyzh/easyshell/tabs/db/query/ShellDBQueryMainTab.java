package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * 数据库查询主标签页，负责SQL的编辑与执行
 * <p>
 * 各数据库共用此标签页，SQL执行、解释、查询保存由
 * {@link ShellQueryTarget} 提供。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBQueryMainTab extends RichTab {

    @Override
    public ShellDBQueryMainTabController controller() {
        return (ShellDBQueryMainTabController) super.controller();
    }

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/query/shellDBQueryMainTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new QuerySVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        ShellQueryTarget target = this.target();
        ShellQuery query = this.query();
        String queryName = query == null ? null : query.getName();
        if (queryName == null) {
            queryName = I18nHelper.newQuery();
        }
        // 设置提示文本
        if (this.controller().isUnsaved()) {
            this.text("* " + queryName + "@" + target.scope() + "(" + target.connectName() + ")");
        } else {
            this.text(queryName + "@" + target.scope() + "(" + target.connectName() + ")");
        }
    }

    /**
     * 获取查询对象
     *
     * @return 查询对象
     */
    public ShellQuery query() {
        return this.controller().getQuery();
    }

    /**
     * 获取查询id
     *
     * @return 查询id
     */
    public String queryId() {
        return this.query().getUid();
    }

    /**
     * 获取查询页目标
     *
     * @return 查询页目标
     */
    public ShellQueryTarget target() {
        return this.controller().getTarget();
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return this.controller().isUnsaved();
    }

    /**
     * 初始化
     *
     * @param query  查询对象
     * @param target 查询页目标
     */
    public void init(ShellQuery query, ShellQueryTarget target) {
        this.controller().init(query, target);
        this.flush();
    }

    /**
     * 创建实例
     *
     * @param query  查询对象
     * @param target 查询页目标
     * @return 实例对象
     */
    public static ShellDBQueryMainTab of(ShellQuery query, ShellQueryTarget target) {
        ShellDBQueryMainTab tab = new ShellDBQueryMainTab();
        tab.init(query, target);
        return tab;
    }
}
