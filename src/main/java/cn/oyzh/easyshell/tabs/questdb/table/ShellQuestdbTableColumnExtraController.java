package cn.oyzh.easyshell.tabs.questdb.table;

import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.questdb.object.QuestdbColumn;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableColumnExtraController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;

/**
 * QuestDB 字段扩展属性控制器。
 * <p>
 * 只开放 QuestDB 真实支持的列级属性：SYMBOL 列索引、指定时间戳列（TIMESTAMP）与 DEDUP UPSERT KEY；
 * 自增、默认值等不支持项不出现在面板中。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbTableColumnExtraController extends ShellDBTableColumnExtraController<QuestdbColumn, ShellQuestdbClient> {

    @FXML
    private FXHBox indexedBox;

    @FXML
    private FXCheckBox indexed;

    @FXML
    private FXHBox designatedBox;

    @FXML
    private FXCheckBox designated;

    @FXML
    private FXHBox upsertKeyBox;

    @FXML
    private FXCheckBox upsertKey;

    private final ChangeListener<String> typeListener =
            (observable, oldValue, newValue) -> this.doInit();

    @Override
    public void init(QuestdbColumn column, ShellQuestdbClient dbClient) {
        this.ignoreChanged = true;
        try {
            if (this.column != null) {
                this.column.typeProperty().removeListener(this.typeListener);
            }
            this.column = column;
            this.dbClient = dbClient;
            if (this.column != null) {
                this.column.typeProperty().addListener(this.typeListener);
            }
        } finally {
            this.ignoreChanged = false;
        }
        this.doInit();
    }

    /**
     * 按字段类型刷新扩展控件可见性与取值
     */
    private void doInit() {
        if (this.column == null) {
            this.setBoxVisible(this.indexedBox, false);
            this.setBoxVisible(this.designatedBox, false);
            this.setBoxVisible(this.upsertKeyBox, false);
            return;
        }
        this.ignoreChanged = true;
        try {
            boolean symbol = this.column.isSymbol();
            boolean timestamp = "TIMESTAMP".equals(this.column.typeName());
            this.indexed.setSelected(symbol && this.column.isIndexed());
            this.designated.setSelected(timestamp && this.column.isDesignated());
            this.upsertKey.setSelected(this.column.isUpsertKey());
            this.setBoxVisible(this.indexedBox, symbol);
            this.setBoxVisible(this.designatedBox, timestamp);
            this.setBoxVisible(this.upsertKeyBox, true);
        } finally {
            this.ignoreChanged = false;
        }
    }

    /**
     * 设置控件可见性
     */
    private void setBoxVisible(FXHBox box, boolean visible) {
        box.setVisible(visible);
        box.setManaged(visible);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.indexed.selectedChanged((observable, oldValue, newValue) -> this.apply());
        this.designated.selectedChanged((observable, oldValue, newValue) -> this.apply());
        this.upsertKey.selectedChanged((observable, oldValue, newValue) -> this.apply());
    }

    /**
     * 写回字段扩展属性
     */
    private void apply() {
        if (this.ignoreChanged || this.column == null) {
            return;
        }
        try {
            if (this.indexedBox.isVisible()) {
                this.column.setIndexed(this.indexed.isSelected());
            }
            if (this.designatedBox.isVisible()) {
                this.column.setDesignated(this.designated.isSelected());
            }
            this.column.setUpsertKey(this.upsertKey.isSelected());
            this.column.setChanged(true);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
