package cn.oyzh.easyshell.tabs.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.plus.gui.svg.glyph.database.SequenceSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * 序列设计标签页
 * <p>
 * 各数据库共用此标签页，序列的 DBClient 操作与 SQL 预览由 {@link ShellSequenceTarget} 提供。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public class ShellDBSequenceDesignTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/sequence/shellDBSequenceDesignTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SequenceSVGGlyph graphic = (SequenceSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new SequenceSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        String name = this.sequenceName();
        if (StringUtil.isBlank(name)) {
            name = I18nHelper.unnamedSequence();
        }
        if (this.isUnsaved()) {
            this.text("* " + name + "@" + this.scope() + "(" + this.connectName() + ")");
        } else {
            this.text(name + "@" + this.scope() + "(" + this.connectName() + ")");
        }
    }

    /**
     * 获取序列对象
     *
     * @return 序列对象
     */
    public DBSequence sequence() {
        return this.controller().getSequence();
    }

    /**
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String sequenceName() {
        DBSequence sequence = this.sequence();
        return sequence == null ? null : sequence.getName();
    }

    /**
     * 获取序列所属范围
     *
     * @return 范围名称
     */
    public String scope() {
        ShellSequenceTarget<?> target = this.target();
        if (target == null) {
            return null;
        }
        // 库级方言没有模式维度，标题与标签查找回退到库名
        return target.schema() != null ? target.schema() : target.dbName();
    }

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String connectName() {
        ShellSequenceTarget<?> target = this.target();
        return target == null ? null : target.connectName();
    }

    /**
     * 获取序列设计目标
     *
     * @return 设计目标
     */
    public ShellSequenceTarget<?> target() {
        return this.controller().getTarget();
    }

    /**
     * 初始化
     *
     * @param sequence 查询对象
     * @param target   序列设计目标
     */
    public void init(DBSequence sequence, ShellSequenceTarget<?> target) {
        this.controller().init(sequence, target);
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
    public ShellDBSequenceDesignTabController controller() {
        return (ShellDBSequenceDesignTabController) super.controller();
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
