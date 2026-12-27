package cn.oyzh.easyshell.tabs.db.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.plus.gui.svg.glyph.database.FunctionSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * 统一函数设计标签页
 * <p>
 * 各数据库共用此标签页，函数的 DBClient 操作与 SQL 预览由 {@link ShellFunctionTarget} 提供，
 * 方言特有高级特性由公共控制器动态加载。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDBFunctionDesignTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/routine/shellDBFunctionDesignTab.fxml";
    }

    @Override
    public void flushGraphic() {
        FunctionSVGGlyph graphic = (FunctionSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new FunctionSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        String name = this.functionName();
        if (StringUtil.isBlank(name)) {
            name = I18nHelper.unnamedFunction();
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
     * 执行 function 操作。
     *
     * @return 处理结果。
     */
    public DBFunction function() {
        return this.controller().getFunction();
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
     * 执行 functionName 操作。
     *
     * @return 处理结果。
     */
    public String functionName() {
        DBFunction function = this.function();
        return function == null ? null : function.getName();
    }

    /**
     * 执行 scope 操作。
     *
     * @return 处理结果。
     */
    public String scope() {
        ShellFunctionTarget<?> target = this.target();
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
        ShellFunctionTarget<?> target = this.target();
        return target == null ? null : target.connectName();
    }

    /**
     * 执行 target 操作。
     *
     * @return 处理结果。
     */
    public ShellFunctionTarget<?> target() {
        return this.controller().getTarget();
    }

    /**
     * 初始化
     *
     * @param function 函数对象
     * @param target   设计目标
     */
    public void init(DBFunction function, ShellFunctionTarget<?> target) {
        this.controller().init(function, target);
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
    public ShellDBFunctionDesignTabController controller() {
        return (ShellDBFunctionDesignTabController) super.controller();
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
