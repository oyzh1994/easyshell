package cn.oyzh.easyshell.tabs.derby.routine;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;

/**
 * Derby 函数/过程统一设计页的高级面板。
 * <p>
 * Derby 例程必须绑定到 JVM classpath 上的外部 Java 方法（{@code EXTERNAL NAME}），
 * 不支持内联源码，因此面板直接维护外部方法名与 DETERMINISTIC。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDerbyRoutineAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private ClearableTextField method;

    @FXML
    private FXCheckBox deterministic;

    @Override
    public void init(ShellRoutineTarget target, DBRoutine routine, boolean newData) {
        this.method.setText(routine instanceof DerbyRoutine derby ? derby.getExternalName() : null);
        this.deterministic.setSelected(routine instanceof DerbyRoutine derby && derby.isDeterministic());
    }

    @Override
    public void apply(DBRoutine routine) {
        DerbyRoutineAdvancedSupport.apply(routine instanceof DerbyRoutine derby ? derby : null,
                this.method.getTextTrim(), this.deterministic.isSelected());
    }

    @Override
    public String validate(DBRoutine routine) {
        String key = DerbyRoutineAdvancedSupport.validate(routine instanceof DerbyRoutine derby ? derby : null);
        return key == null ? null : I18nResourceBundle.i18nString(key);
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.method, listener);
        DBStatusListenerManager.bindListener(this.deterministic, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.method, listener);
        DBStatusListenerManager.unbindListener(this.deterministic, listener);
    }
}
