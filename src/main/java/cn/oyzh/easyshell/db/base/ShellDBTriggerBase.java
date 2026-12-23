package cn.oyzh.easyshell.db.base;

import cn.oyzh.easyshell.db.ShellDBTriggerControlHelper;
import cn.oyzh.easyshell.db.trigger.ShellDBTrigger;
import cn.oyzh.fx.db.ui.DBTriggerPolicyComboBox;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;

import java.util.Objects;

/**
 * 触发器模型公共基类
 * <p>
 * 触发器设计页通过 FXML 的 {@code valueName} 反射调用模型实例的控件入口，
 * 因此控件方法落在模型上。各方言重复的入口统一转发到
 * {@link ShellDBTriggerControlHelper}，方言只提供策略下拉框所需的方言标识。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public abstract class ShellDBTriggerBase extends DBTriggerBase implements ShellDBTrigger {

    /**
     * 当前是否启用
     */
    private boolean enabled = true;

    /**
     * 原始是否启用
     */
    private boolean originalEnabled = true;

    /**
     * 触发语句变化回调（仅用于同步界面完整定义展示，不参与保存逻辑）
     */
    private transient Runnable definitionChangeListener;

    public ShellDBTriggerBase(DBDialect dialect) {
        super(dialect);
    }

    /**
     * 设置触发语句变化回调
     *
     * @param listener 回调
     */
    public void setDefinitionChangeListener(Runnable listener) {
        this.definitionChangeListener = listener;
    }

    /**
     * 通知完整定义展示刷新。
     * <p>名称、策略等影响完整定义拼装的字段由行内控件修改后调用。</p>
     */
    public void notifyDefinitionChanged() {
        if (this.definitionChangeListener != null) {
            this.definitionChangeListener.run();
        }
    }

    @Override
    public void setDefinition(String definition) {
        String oldDefinition = this.getDefinition();
        super.setDefinition(definition);
        if (this.definitionChangeListener != null && !Objects.equals(oldDefinition, definition)) {
            this.definitionChangeListener.run();
        }
    }

    @Override
    public boolean isEnabled() {
        return this.enabled;
    }

    @Override
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public boolean originalEnabled() {
        return this.originalEnabled;
    }

    @Override
    public void setOriginalEnabled(boolean enabled) {
        this.originalEnabled = enabled;
    }

    /**
     * 初始化启用状态（加载/新建时同时写入原始状态）
     *
     * @param enabled 是否启用
     */
    public void initEnabled(boolean enabled) {
        this.enabled = enabled;
        this.originalEnabled = enabled;
    }

    /**
     * 从源触发器复制启用状态
     *
     * @param trigger 源触发器
     */
    public void copyTriggerEnabled(ShellDBTrigger trigger) {
        if (trigger == null) {
            return;
        }
        this.enabled = trigger.isEnabled();
        this.originalEnabled = trigger.isEnabled();
    }

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBTriggerControlHelper.nameControl(this);
    }

    /**
     * 创建触发策略选择控件
     *
     * @return 触发策略选择控件
     */
    public DBTriggerPolicyComboBox getPolicyControl() {
        return ShellDBTriggerControlHelper.policyControl(new DBTriggerPolicyComboBox(this.getDialect()), this);
    }

    /**
     * 创建定义编辑控件
     *
     * @return 定义编辑控件
     */
    public EditorEnlargeTextFiled getDefinitionControl() {
        return ShellDBTriggerControlHelper.definitionControl(this);
    }

    /**
     * 创建是否启用选择控件
     *
     * @return 是否启用选择控件
     */
    public FXCheckBox getEnabledControl() {
        return ShellDBTriggerControlHelper.enabledControl(this);
    }
}
