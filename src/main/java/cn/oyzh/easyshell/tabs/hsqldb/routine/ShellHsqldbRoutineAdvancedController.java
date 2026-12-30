package cn.oyzh.easyshell.tabs.hsqldb.routine;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;

/**
 * Hsqldb 函数/过程统一设计页的高级面板。
 * <p>
 * 维护 SQL/PSM 例程的 DETERMINISTIC 与 SQL 数据访问特征。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbRoutineAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private FXCheckBox deterministic;

    @FXML
    private FXComboBox<String> dataAccess;

    @Override
    public void init(ShellRoutineTarget target, DBRoutine routine, boolean newData) {
        if (this.dataAccess.getItems().isEmpty()) {
            this.dataAccess.addItems(HsqldbRoutineAdvancedSupport.DATA_ACCESS_OPTIONS);
        }
        this.deterministic.setSelected(routine instanceof HsqldbRoutine hsqldb && hsqldb.isDeterministic());
        String access = routine instanceof HsqldbRoutine hsqldb ? hsqldb.getDataAccess() : null;
        if (access == null || access.isBlank()) {
            access = routine instanceof HsqldbRoutine hsqldb && hsqldb.isProcedure()
                    ? "MODIFIES SQL DATA" : "CONTAINS SQL";
        }
        if (this.dataAccess.containsItem(access)) {
            this.dataAccess.value(access);
        } else {
            this.dataAccess.value(HsqldbRoutineAdvancedSupport.DATA_ACCESS_OPTIONS.getFirst());
        }
    }

    @Override
    public void apply(DBRoutine routine) {
        HsqldbRoutineAdvancedSupport.apply(routine instanceof HsqldbRoutine hsqldb ? hsqldb : null,
                this.deterministic.isSelected(), this.dataAccess.value());
    }

    @Override
    public String validate(DBRoutine routine) {
        String key = HsqldbRoutineAdvancedSupport.validate(routine instanceof HsqldbRoutine hsqldb ? hsqldb : null);
        return key == null ? null : I18nResourceBundle.i18nString(key);
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.deterministic, listener);
        DBStatusListenerManager.bindListener(this.dataAccess, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.deterministic, listener);
        DBStatusListenerManager.unbindListener(this.dataAccess, listener);
    }
}
