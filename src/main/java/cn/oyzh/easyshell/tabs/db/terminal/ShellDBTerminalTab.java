package cn.oyzh.easyshell.tabs.db.terminal;

import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.scene.Cursor;
import cn.oyzh.easyshell.domain.ShellConnect;

/**
 * 数据库终端标签页
 * <p>
 * 各数据库共用此标签页，方言终端面板的创建及作用域差异由
 * {@link ShellTerminalTarget} 提供。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBTerminalTab extends RichTab {

    @Override
    public ShellDBTerminalTabController controller() {
        return (ShellDBTerminalTabController) super.controller();
    }

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/terminal/shellDBTerminalTab.fxml";
    }

    @Override
    public void flushGraphic() {
        TerminalSVGGlyph graphic = (TerminalSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TerminalSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        ShellTerminalTarget target = this.target();
        String title = this.scope();
        // 库与模式分层时，标题带上所属库，便于区分同名模式
        String database = target == null ? null : target.database();
        if (title != null && database != null) {
            title = database + "." + title;
        }
        if (title != null && this.client() != null) {
            title = title + "(" + this.client().connectName() + ")";
        }
        this.text(title);
    }

    /**
     * 初始化
     *
     * @param target 终端目标
     */
    public void init(ShellTerminalTarget target) {
        this.controller().init(target);
        this.flush();
    }

    /**
     * 获取终端目标
     *
     * @return 终端目标
     */
    public ShellTerminalTarget target() {
        return this.controller().getTarget();
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellBaseClient client() {
        return this.controller().client();
    }

    /**
     * 获取作用域名称
     *
     * @return 作用域名称
     */
    public String scope() {
        ShellTerminalTarget target = this.target();
        return target == null ? null : target.scope();
    }

    /**
     * 获取连接信息
     *
     * @return 连接信息
     */
    public ShellConnect shellConnect() {
        return this.controller().shellConnect();
    }
}
