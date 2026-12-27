package cn.oyzh.easyshell.tabs.db.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.plus.gui.svg.glyph.database.ProcedureSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * 统一存储过程设计标签页
 * <p>
 * 各数据库共用此标签页，过程的 DBClient 操作与 SQL 预览由 {@link ShellProcedureTarget} 提供，
 * 方言特有高级特性由公共控制器动态加载。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDBProcedureDesignTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/routine/shellDBProcedureDesignTab.fxml";
    }

    @Override
    public void flushGraphic() {
        ProcedureSVGGlyph graphic = (ProcedureSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new ProcedureSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        String name = this.procedureName();
        if (StringUtil.isBlank(name)) {
            name = I18nHelper.unnamedProcedure();
        } else if (StringUtil.isNotBlank(this.specificName())) {
            name = name + "." + this.specificName();
        }
        if (this.isUnsaved()) {
            this.text("* " + name + "@" + this.scope() + "(" + this.connectName() + ")");
        } else {
            this.text(name + "@" + this.scope() + "(" + this.connectName() + ")");
        }
    }

    /**
     * 执行 procedure 操作。
     *
     * @return 处理结果。
     */
    public DBProcedure procedure() {
        return this.controller().getProcedure();
    }

    /**
     * 获取具体名称（DB2 重载例程用）
     *
     * @return 具体名称
     */
    public String specificName() {
        return this.controller().specificName();
    }

    /**
     * 执行 procedureName 操作。
     *
     * @return 处理结果。
     */
    public String procedureName() {
        DBProcedure procedure = this.procedure();
        return procedure == null ? null : procedure.getName();
    }

    /**
     * 执行 scope 操作。
     *
     * @return 处理结果。
     */
    public String scope() {
        ShellProcedureTarget<?> target = this.target();
        if (target == null) {
            return null;
        }
        return StringUtil.isBlank(target.schema()) ? target.dbName() : target.schema();
    }

    /**
     * 执行 connectName 操作。
     *
     * @return 处理结果。
     */
    public String connectName() {
        ShellProcedureTarget<?> target = this.target();
        return target == null ? null : target.connectName();
    }

    /**
     * 执行 target 操作。
     *
     * @return 处理结果。
     */
    public ShellProcedureTarget<?> target() {
        return this.controller().getTarget();
    }

    /**
     * 初始化
     *
     * @param procedure 过程对象
     * @param target    设计目标
     */
    public void init(DBProcedure procedure, ShellProcedureTarget<?> target) {
        this.controller().init(procedure, target);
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
    public ShellDBProcedureDesignTabController controller() {
        return (ShellDBProcedureDesignTabController) super.controller();
    }

    /**
     * 判断是否Unsaved。
     *
     * @return 判断结果。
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
