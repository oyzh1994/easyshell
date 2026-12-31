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
import cn.oyzh.common.util.StringUtil;

/**
 * Derby 函数/过程统一设计页的高级面板。
 * <p>
 * 定义来源在「定义」页签维护（对应 Derby 的 Java 源码）；本面板把原 Derby 独立设计页的
 * 「方式」收敛为一个可选项：勾选后改用外部 Java 方法名生成 {@code CREATE ALIAS ... FOR}。
 * DETERMINISTIC 仍保留为高级特性。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDerbyRoutineAdvancedController implements ShellDBRoutineAdvanced {

    @FXML
    private FXCheckBox externalMethod;

    @FXML
    private ClearableTextField method;

    @FXML
    private FXCheckBox deterministic;

    /**
     * 方式切换监听只绑定一次，避免刷新页面时重复注册
     */
    private boolean modeListenerBound;

    @Override
    public void init(ShellRoutineTarget target, DBRoutine routine, boolean newData) {
        boolean external = !newData && routine instanceof DerbyRoutine derby
                && (derby.isExternalMethodMode() || StringUtil.isNotBlank(derby.getExternalName()));
        this.externalMethod.setSelected(external);
        this.method.setText(routine instanceof DerbyRoutine derby ? derby.getExternalName() : null);
        this.method.setDisable(!external);
        this.deterministic.setSelected(routine instanceof DerbyRoutine derby && derby.isDeterministic());
        if (!this.modeListenerBound) {
            this.externalMethod.selectedChanged((observable, oldValue, newValue) -> {
                this.method.setDisable(!Boolean.TRUE.equals(newValue));
            });
            this.modeListenerBound = true;
        }
    }

    @Override
    public void apply(DBRoutine routine) {
        DerbyRoutineAdvancedSupport.apply(routine instanceof DerbyRoutine derby ? derby : null,
                this.externalMethod.isSelected(), this.method.getTextTrim(), this.deterministic.isSelected());
    }

    @Override
    public String validate(DBRoutine routine) {
        String key = DerbyRoutineAdvancedSupport.validate(routine instanceof DerbyRoutine derby ? derby : null);
        return key == null ? null : I18nResourceBundle.i18nString(key);
    }

    @Override
    public void bindChanged(DBStatusListener listener) {
        DBStatusListenerManager.bindListener(this.externalMethod, listener);
        DBStatusListenerManager.bindListener(this.method, listener);
        DBStatusListenerManager.bindListener(this.deterministic, listener);
    }

    @Override
    public void unbindChanged(DBStatusListener listener) {
        DBStatusListenerManager.unbindListener(this.externalMethod, listener);
        DBStatusListenerManager.unbindListener(this.method, listener);
        DBStatusListenerManager.unbindListener(this.deterministic, listener);
    }
}
