package cn.oyzh.easyshell.tabs.db.event;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.event.ShellEventTarget;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.plus.gui.svg.glyph.database.EventSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * 统一事件设计标签页。
 * <p>
 * 各数据库共用此标签页，事件的 CRUD、编辑器与 SQL 预览由 {@link ShellEventTarget} 分派。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellDBEventDesignTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/event/shellDBEventDesignTab.fxml";
    }

    @Override
    public void flushGraphic() {
        EventSVGGlyph graphic = (EventSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new EventSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        String name = this.eventName();
        if (StringUtil.isBlank(name)) {
            name = I18nHelper.unnamedEvent();
        }
        // 设置提示文本
        if (this.isUnsaved()) {
            this.text("* " + name + "@" + this.scope() + "(" + this.connectName() + ")");
        } else {
            this.text(name + "@" + this.scope() + "(" + this.connectName() + ")");
        }
    }

    /**
     * 获取事件对象
     *
     * @return 事件对象
     */
    public DBEvent event() {
        return this.controller().getEvent();
    }

    /**
     * 获取事件名称
     *
     * @return 事件名称
     */
    public String eventName() {
        DBEvent event = this.event();
        return event == null ? null : event.getName();
    }

    /**
     * 获取作用域（库名优先，无库名用模式名）
     *
     * @return 作用域
     */
    public String scope() {
        ShellEventTarget<?> target = this.target();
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
        ShellEventTarget<?> target = this.target();
        return target == null ? null : target.connectName();
    }

    /**
     * 获取设计目标
     *
     * @return 设计目标
     */
    public ShellEventTarget<?> target() {
        return this.controller().getTarget();
    }

    /**
     * 初始化
     *
     * @param event  事件对象
     * @param target 设计目标
     */
    public void init(DBEvent event, ShellEventTarget<?> target) {
        this.controller().init(event, target);
        this.flush();
    }

    /** 重命名后原地刷新（不关闭 tab），保持位置与选中态。 */
    public void reloadRenamed(String newName) {
        this.controller().reloadRenamed(newName);
        this.flush();
    }

    @Override
    public ShellDBEventDesignTabController controller() {
        return (ShellDBEventDesignTabController) super.controller();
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
