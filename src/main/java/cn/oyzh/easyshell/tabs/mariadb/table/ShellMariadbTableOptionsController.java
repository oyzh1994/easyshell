package cn.oyzh.easyshell.tabs.mariadb.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.fx.db.ShellDBCharsetComboBox;
import cn.oyzh.easyshell.fx.mariadb.ShellMariadbCollationComboBox;
import cn.oyzh.easyshell.fx.mariadb.table.ShellMariadbEngineComboBox;
import cn.oyzh.easyshell.fx.mariadb.table.ShellMariadbRowFormatComboBox;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.easyshell.mariadb.object.MariadbTable;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * MySQL 表选项面板。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellMariadbTableOptionsController implements ShellDBTableOptions {

    @FXML
    private ShellMariadbEngineComboBox tableEngine;

    @FXML
    private ShellDBCharsetComboBox tableCharset;

    @FXML
    private ShellMariadbCollationComboBox tableCollation;

    @FXML
    private FXHBox tableRowFormatBox;

    @FXML
    private ShellMariadbRowFormatComboBox tableRowFormat;

    @FXML
    private FXHBox tableAutoIncrementBox;

    @FXML
    private NumberTextField tableAutoIncrement;

    private boolean bound;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        ShellMariadbClient client = (ShellMariadbClient) target.client();
        this.tableEngine.init(client);
        this.tableCharset.init(client);
        if (newData) {
            this.tableEngine.select("innoDB");
        } else if (table instanceof MariadbTable mariadb) {
            this.tableEngine.select(mariadb.getEngine());
            this.tableCharset.select(mariadb.getCharset());
            this.tableCollation.init(mariadb.getCharset(), client);
            this.tableCollation.select(mariadb.getCollation());
            if (mariadb.isInnoDB()) {
                this.tableRowFormatBox.display();
                this.tableRowFormat.select(mariadb.getRowFormat());
            }
            if (mariadb.hasAutoIncrement()) {
                this.tableAutoIncrementBox.display();
                this.tableAutoIncrement.setValue(mariadb.getAutoIncrement());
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
        if (!(table instanceof MariadbTable mariadb)) {
            return;
        }
        String engine = this.tableEngine.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(engine, mariadb.getEngine())) {
            mariadb.setEngine(engine);
        }
        String charset = this.tableCharset.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(charset, mariadb.getCharset())) {
            mariadb.setCharset(charset);
        }
        String collation = this.tableCollation.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(collation, mariadb.getCollation())) {
            mariadb.setCollation(collation);
        }
        if (this.tableRowFormatBox.isVisible()) {
            String rowFormat = this.tableRowFormat.getValue();
            if (!StringUtil.equalsIgnoreCase(rowFormat, mariadb.getRowFormat())) {
                mariadb.setRowFormat(rowFormat);
            }
        }
        if (this.tableAutoIncrementBox.isVisible()) {
            Long autoIncrement = this.tableAutoIncrement.getLongValue();
            if (!Objects.equals(autoIncrement, mariadb.getAutoIncrement())) {
                mariadb.setAutoIncrement(autoIncrement);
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
