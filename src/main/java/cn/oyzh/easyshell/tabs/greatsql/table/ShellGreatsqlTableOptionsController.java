package cn.oyzh.easyshell.tabs.greatsql.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.fx.db.ui.DBCharsetComboBox;
import cn.oyzh.easyshell.fx.greatsql.ShellGreatsqlCollationComboBox;
import cn.oyzh.easyshell.fx.greatsql.table.ShellGreatsqlEngineComboBox;
import cn.oyzh.easyshell.fx.greatsql.table.ShellGreatsqlRowFormatComboBox;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableOptions;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.greatsql.object.GreatsqlTable;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import javafx.fxml.FXML;

import java.util.Objects;

/**
 * GreatSQL 表选项面板。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellGreatsqlTableOptionsController implements ShellDBTableOptions {

    @FXML
    private ShellGreatsqlEngineComboBox tableEngine;

    @FXML
    private DBCharsetComboBox tableCharset;

    @FXML
    private ShellGreatsqlCollationComboBox tableCollation;

    @FXML
    private FXHBox tableRowFormatBox;

    @FXML
    private ShellGreatsqlRowFormatComboBox tableRowFormat;

    @FXML
    private FXHBox tableAutoIncrementBox;

    @FXML
    private NumberTextField tableAutoIncrement;

    private boolean bound;

    @Override
    public void init(ShellTableTarget<?> target, DBTable table, boolean newData) {
        ShellGreatsqlClient client = (ShellGreatsqlClient) target.client();
        this.tableEngine.init(client);
        this.tableCharset.init(client);
        if (newData) {
            this.tableEngine.select("innoDB");
        } else if (table instanceof GreatsqlTable greatsql) {
            this.tableEngine.select(greatsql.getEngine());
            this.tableCharset.select(greatsql.getCharset());
            this.tableCollation.init(greatsql.getCharset(), client);
            this.tableCollation.select(greatsql.getCollation());
            if (greatsql.isInnoDB()) {
                this.tableRowFormatBox.display();
                this.tableRowFormat.select(greatsql.getRowFormat());
            }
            if (greatsql.hasAutoIncrement()) {
                this.tableAutoIncrementBox.display();
                this.tableAutoIncrement.setValue(greatsql.getAutoIncrement());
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
        if (!(table instanceof GreatsqlTable greatsql)) {
            return;
        }
        String engine = this.tableEngine.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(engine, greatsql.getEngine())) {
            greatsql.setEngine(engine);
        }
        String charset = this.tableCharset.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(charset, greatsql.getCharset())) {
            greatsql.setCharset(charset);
        }
        String collation = this.tableCollation.getSelectedItem();
        if (!StringUtil.equalsIgnoreCase(collation, greatsql.getCollation())) {
            greatsql.setCollation(collation);
        }
        if (this.tableRowFormatBox.isVisible()) {
            String rowFormat = this.tableRowFormat.getValue();
            if (!StringUtil.equalsIgnoreCase(rowFormat, greatsql.getRowFormat())) {
                greatsql.setRowFormat(rowFormat);
            }
        }
        if (this.tableAutoIncrementBox.isVisible()) {
            Long autoIncrement = this.tableAutoIncrement.getLongValue();
            if (!Objects.equals(autoIncrement, greatsql.getAutoIncrement())) {
                greatsql.setAutoIncrement(autoIncrement);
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
