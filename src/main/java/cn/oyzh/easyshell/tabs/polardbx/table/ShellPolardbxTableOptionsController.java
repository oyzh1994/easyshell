package cn.oyzh.easyshell.tabs.polardbx.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.fx.db.ui.DBCharsetComboBox;
import cn.oyzh.easyshell.fx.polardbx.ShellPolardbxCollationComboBox;
import cn.oyzh.easyshell.fx.polardbx.table.ShellPolardbxEngineComboBox;
import cn.oyzh.easyshell.fx.polardbx.table.ShellPolardbxRowFormatComboBox;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.easyshell.polardbx.object.PolardbxTable;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * MySQL 表选项面板。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellPolardbxTableOptionsController implements ShellDBTableOptions {

    @FXML
    private ShellPolardbxEngineComboBox tableEngine;

    @FXML
    private DBCharsetComboBox tableCharset;

    @FXML
    private ShellPolardbxCollationComboBox tableCollation;

    @FXML
    private FXHBox tableRowFormatBox;

    @FXML
    private ShellPolardbxRowFormatComboBox tableRowFormat;

    @FXML
    private FXHBox tableAutoIncrementBox;

    @FXML
    private NumberTextField tableAutoIncrement;

    private boolean bound;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        ShellPolardbxClient client = (ShellPolardbxClient) target.client();
        this.tableEngine.init(client);
        this.tableCharset.init(client);
        if (newData) {
            this.tableEngine.select("innoDB");
        } else if (table instanceof PolardbxTable polardb) {
            this.tableEngine.select(polardb.getEngine());
            this.tableCharset.select(polardb.getCharset());
            this.tableCollation.init(polardb.getCharset(), client);
            this.tableCollation.select(polardb.getCollation());
            if (polardb.isInnoDB()) {
                this.tableRowFormatBox.display();
                this.tableRowFormat.select(polardb.getRowFormat());
            }
            if (polardb.hasAutoIncrement()) {
                this.tableAutoIncrementBox.display();
                this.tableAutoIncrement.setValue(polardb.getAutoIncrement());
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
        if (!(table instanceof PolardbxTable polardb)) {
            return;
        }
        String engine = this.tableEngine.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(engine, polardb.getEngine())) {
            polardb.setEngine(engine);
        }
        String charset = this.tableCharset.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(charset, polardb.getCharset())) {
            polardb.setCharset(charset);
        }
        String collation = this.tableCollation.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(collation, polardb.getCollation())) {
            polardb.setCollation(collation);
        }
        if (this.tableRowFormatBox.isVisible()) {
            String rowFormat = this.tableRowFormat.getValue();
            if (!StringUtil.equalsIgnoreCase(rowFormat, polardb.getRowFormat())) {
                polardb.setRowFormat(rowFormat);
            }
        }
        if (this.tableAutoIncrementBox.isVisible()) {
            Long autoIncrement = this.tableAutoIncrement.getLongValue();
            if (!Objects.equals(autoIncrement, polardb.getAutoIncrement())) {
                polardb.setAutoIncrement(autoIncrement);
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
