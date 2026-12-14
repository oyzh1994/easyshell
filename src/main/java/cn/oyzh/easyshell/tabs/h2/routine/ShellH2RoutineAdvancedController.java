package cn.oyzh.easyshell.tabs.h2.routine;

import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBRoutineAdvanced;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.routine.DBRoutineSchema;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;

/**
 * H2 函数/过程统一设计页的高级面板。
 * <p>
 * 定义来源在「定义」页签维护（对应 H2 的 Java 源码）；本面板把原 H2 独立设计页的
 * 「方式」收敛为一个可选项：勾选后改用外部 Java 方法名生成 {@code CREATE ALIAS ... FOR}。
 * DETERMINISTIC 仍保留为高级特性。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellH2RoutineAdvancedController implements ShellDBRoutineAdvanced {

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
    public void init(ShellRoutineTarget target, DBRoutineSchema routine, boolean newData) {
        boolean external = !newData && routine instanceof H2Routine h2
                && (h2.isExternalMethodMode() || cn.oyzh.common.util.StringUtil.isNotBlank(h2.getExternalName()));
        this.externalMethod.setSelected(external);
        this.method.setText(routine instanceof H2Routine h2 ? h2.getExternalName() : null);
        this.method.setDisable(!external);
        this.deterministic.setSelected(routine instanceof H2Routine h2 && h2.isDeterministic());
        if (!this.modeListenerBound) {
            this.externalMethod.selectedChanged((observable, oldValue, newValue) -> {
                this.method.setDisable(!Boolean.TRUE.equals(newValue));
            });
            this.modeListenerBound = true;
        }
    }

    @Override
    public void apply(DBRoutineSchema routine) {
        H2RoutineAdvancedSupport.apply(routine instanceof H2Routine h2 ? h2 : null,
                this.externalMethod.isSelected(), this.method.getTextTrim(), this.deterministic.isSelected());
    }

    /**
     * 校验当前例程定义来源，供设计页按需调用。
     *
     * @param routine 例程对象
     * @return 校验错误文案，{@code null} 表示通过
     */
    @Override
    public String validate(DBRoutineSchema routine) {
        String key = H2RoutineAdvancedSupport.validate(routine instanceof H2Routine h2 ? h2 : null);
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
