package cn.oyzh.easyshell.tabs.mysql.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.fx.db.ShellDBCharsetComboBox;
import cn.oyzh.easyshell.fx.mysql.ShellMysqlCollationComboBox;
import cn.oyzh.easyshell.fx.mysql.table.ShellMysqlEngineComboBox;
import cn.oyzh.easyshell.fx.mysql.table.ShellMysqlRowFormatComboBox;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.object.MysqlTable;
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
public class ShellMysqlTableOptionsController implements ShellDBTableOptions {

    @FXML
    private ShellMysqlEngineComboBox tableEngine;

    @FXML
    private ShellDBCharsetComboBox tableCharset;

    @FXML
    private ShellMysqlCollationComboBox tableCollation;

    @FXML
    private FXHBox tableRowFormatBox;

    @FXML
    private ShellMysqlRowFormatComboBox tableRowFormat;

    @FXML
    private FXHBox tableAutoIncrementBox;

    @FXML
    private NumberTextField tableAutoIncrement;

    private boolean bound;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        ShellMysqlClient client = (ShellMysqlClient) target.client();
        this.tableEngine.init(client);
        this.tableCharset.init(client);
        if (newData) {
            this.tableEngine.select("innoDB");
        } else if (table instanceof MysqlTable mysql) {
            this.tableEngine.select(mysql.getEngine());
            this.tableCharset.select(mysql.getCharset());
            this.tableCollation.init(mysql.getCharset(), client);
            this.tableCollation.select(mysql.getCollation());
            if (mysql.isInnoDB()) {
                this.tableRowFormatBox.display();
                this.tableRowFormat.select(mysql.getRowFormat());
            }
            if (mysql.hasAutoIncrement()) {
                this.tableAutoIncrementBox.display();
                this.tableAutoIncrement.setValue(mysql.getAutoIncrement());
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
        if (!(table instanceof MysqlTable mysql)) {
            return;
        }
        String engine = this.tableEngine.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(engine, mysql.getEngine())) {
            mysql.setEngine(engine);
        }
        String charset = this.tableCharset.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(charset, mysql.getCharset())) {
            mysql.setCharset(charset);
        }
        String collation = this.tableCollation.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(collation, mysql.getCollation())) {
            mysql.setCollation(collation);
        }
        if (this.tableRowFormatBox.isVisible()) {
            String rowFormat = this.tableRowFormat.getValue();
            if (!StringUtil.equalsIgnoreCase(rowFormat, mysql.getRowFormat())) {
                mysql.setRowFormat(rowFormat);
            }
        }
        if (this.tableAutoIncrementBox.isVisible()) {
            Long autoIncrement = this.tableAutoIncrement.getLongValue();
            if (!Objects.equals(autoIncrement, mysql.getAutoIncrement())) {
                mysql.setAutoIncrement(autoIncrement);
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
