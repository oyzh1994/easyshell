package cn.oyzh.easyshell.tabs.tidb.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.fx.db.ui.DBCharsetComboBox;
import cn.oyzh.easyshell.fx.tidb.ShellTidbCollationComboBox;
import cn.oyzh.easyshell.fx.tidb.table.ShellTidbEngineComboBox;
import cn.oyzh.easyshell.fx.tidb.table.ShellTidbRowFormatComboBox;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.tidb.object.TidbTable;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * TiDB 表选项面板。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellTidbTableOptionsController implements ShellDBTableOptions {

    @FXML
    private ShellTidbEngineComboBox tableEngine;

    @FXML
    private DBCharsetComboBox tableCharset;

    @FXML
    private ShellTidbCollationComboBox tableCollation;

    @FXML
    private FXHBox tableRowFormatBox;

    @FXML
    private ShellTidbRowFormatComboBox tableRowFormat;

    @FXML
    private FXHBox tableAutoIncrementBox;

    @FXML
    private NumberTextField tableAutoIncrement;

    private boolean bound;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        ShellTidbClient client = (ShellTidbClient) target.client();
        this.tableEngine.init(client);
        this.tableCharset.init(client);
        if (newData) {
            this.tableEngine.select("innoDB");
        } else if (table instanceof TidbTable tidb) {
            this.tableEngine.select(tidb.getEngine());
            this.tableCharset.select(tidb.getCharset());
            this.tableCollation.init(tidb.getCharset(), client);
            this.tableCollation.select(tidb.getCollation());
            if (tidb.isInnoDB()) {
                this.tableRowFormatBox.display();
                this.tableRowFormat.select(tidb.getRowFormat());
            }
            if (tidb.hasAutoIncrement()) {
                this.tableAutoIncrementBox.display();
                this.tableAutoIncrement.setValue(tidb.getAutoIncrement());
            }
        }
        if (!this.bound) {
            this.tableCharset.selectedItemChanged((observable, oldValue, newValue) -> {
                this.tableCollation.init(newValue, client);
                this.tableCollation.selectFirst();
            });
            this.tableEngine.selectedItemChanged((observable, oldValue, newValue) -> {
                if (this.tableEngine.isInnoDB()) {
                    this.tableRowFormatBox.display();
                    if (this.tableRowFormat.getValue() == null) {
                        this.tableRowFormat.select(3);
                    }
                } else {
                    this.tableRowFormatBox.disappear();
                }
            });
            this.bound = true;
        }
    }

    @Override
    public void apply(DBTable table) {
        if (!(table instanceof TidbTable tidb)) {
            return;
        }
        String engine = this.tableEngine.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(engine, tidb.getEngine())) {
            tidb.setEngine(engine);
        }
        String charset = this.tableCharset.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(charset, tidb.getCharset())) {
            tidb.setCharset(charset);
        }
        String collation = this.tableCollation.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(collation, tidb.getCollation())) {
            tidb.setCollation(collation);
        }
        if (this.tableRowFormatBox.isVisible()) {
            String rowFormat = this.tableRowFormat.getValue();
            if (!StringUtil.equalsIgnoreCase(rowFormat, tidb.getRowFormat())) {
                tidb.setRowFormat(rowFormat);
            }
        }
        if (this.tableAutoIncrementBox.isVisible()) {
            Long autoIncrement = this.tableAutoIncrement.getLongValue();
            if (!Objects.equals(autoIncrement, tidb.getAutoIncrement())) {
                tidb.setAutoIncrement(autoIncrement);
            }
        }
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.tableEngine, listener);
        DBStatusListenerManager.bindListener(this.tableCharset, listener);
        DBStatusListenerManager.bindListener(this.tableCollation, listener);
        DBStatusListenerManager.bindListener(this.tableRowFormat, listener);
        DBStatusListenerManager.bindListener(this.tableAutoIncrement, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.tableEngine, listener);
        DBStatusListenerManager.unbindListener(this.tableCharset, listener);
        DBStatusListenerManager.unbindListener(this.tableCollation, listener);
        DBStatusListenerManager.unbindListener(this.tableRowFormat, listener);
        DBStatusListenerManager.unbindListener(this.tableAutoIncrement, listener);
    }
}
