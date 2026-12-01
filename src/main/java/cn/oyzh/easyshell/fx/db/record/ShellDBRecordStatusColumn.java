package cn.oyzh.easyshell.fx.db.record;

import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.cell.PropertyValueFactory;

/**
 * 统一记录页状态列。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBRecordStatusColumn extends FXTableColumn<DBRecord, Object> {

    /**
     * 构造状态列
     */
    public ShellDBRecordStatusColumn() {
        this.setCellValueFactory(new PropertyValueFactory<>("status"));
        this.setMaxWidth(25);
        this.setRealWidth(25);
        this.setSortable(false);
        this.setResizable(false);
        this.setReorderable(false);
        this.text(I18nHelper.status());
    }

    @Override
    public void initNode() {
        this.showGraphicOnlyLater();
        super.initNode();
    }
}
