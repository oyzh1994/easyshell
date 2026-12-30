package cn.oyzh.easyshell.db;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.easyshell.db.trigger.ShellDBTrigger;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 触发器编辑控件公共构造器。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBTriggerControlHelper {

    /**
     * 构造ShellDBTriggerControlHelper实例
     */
    private ShellDBTriggerControlHelper() {
    }

    /**
     * 构造名称编辑控件（名称为空时自动生成）。
     *
     * @param trigger 触发器
     * @return 名称编辑控件
     */
    public static ClearableTextField nameControl(DBTrigger trigger) {
        ClearableTextField textField = new ClearableTextField();
        textField.setPromptText(I18nHelper.pleaseInputName());
        if (StringUtil.isEmpty(trigger.getName())) {
            trigger.setName(DBUtil.genTriggerName());
        }
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            trigger.setName(newValue);
            notifyDefinitionChanged(trigger);
        });
        textField.setText(trigger.getName());
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造策略选择控件。
     *
     * @param comboBox 方言提供的策略下拉框
     * @param trigger  触发器
     * @param <C>      下拉框类型
     * @return 策略选择控件
     */
    public static <C extends FXComboBox<String>> C policyControl(C comboBox, DBTrigger trigger) {
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            trigger.setPolicy(newValue);
            notifyDefinitionChanged(trigger);
        });
        comboBox.selectFirstIfNull(trigger.getPolicy());
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    private static void notifyDefinitionChanged(DBTrigger trigger) {
        if (trigger instanceof ShellDBTriggerBase base) {
            base.notifyDefinitionChanged();
        }
    }

    /**
     * 构造是否启用选择控件。
     *
     * @param trigger 触发器
     * @return 是否启用选择控件
     */
    public static FXCheckBox enabledControl(ShellDBTrigger trigger) {
        FXCheckBox checkBox = new FXCheckBox();
        checkBox.setSelected(trigger.isEnabled());
        checkBox.selectedChanged((observable, oldValue, newValue) -> {
            trigger.setEnabled(newValue);
            trigger.setChangedFlag("enabled", trigger.isEnabledChanged());
        });
        TableViewUtil.rowOnCtrlS(checkBox);
        TableViewUtil.selectRowOnMouseClicked(checkBox);
        return checkBox;
    }

    /**
     * 构造定义编辑控件。
     *
     * @param trigger 触发器
     * @return 定义编辑控件
     */
    public static EditorEnlargeTextFiled definitionControl(DBTrigger trigger) {
        EditorEnlargeTextFiled textField = new EditorEnlargeTextFiled();
        textField.setFormatType(EditorFormatType.SQL);
        textField.setPromptText(I18nHelper.pleaseInputContent());
        // 先回填再绑定变更监听，避免输入控件回显时规范化空白字符导致模型被误标为已变更
        textField.setText(trigger.getDefinition());
        textField.addTextChangeListener((observable, oldValue, newValue) -> trigger.setDefinition(newValue));
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 将触发器转换为触发器编辑控件。
     *
     * @param trigger 触发器
     * @param creator 控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 触发器编辑控件
     */
    public static <M extends DBTrigger, C extends DBTrigger & ObjectCopier<M>> C of(M trigger, Supplier<C> creator) {
        C control = creator.get();
        control.copy(trigger);
        return control;
    }

    /**
     * 将触发器列表转换为触发器编辑控件列表。
     *
     * @param triggers 触发器列表
     * @param creator  控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 触发器编辑控件列表
     */
    public static <M extends DBTrigger, C extends DBTrigger & ObjectCopier<M>> List<C> of(List<M> triggers, Supplier<C> creator) {
        List<C> controls = new ArrayList<>();
        if (triggers != null) {
            for (M trigger : triggers) {
                controls.add(of(trigger, creator));
            }
        }
        return controls;
    }
}
