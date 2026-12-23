package cn.oyzh.easyshell.db;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 检查约束编辑控件公共构造器。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBCheckControlHelper {

    /**
     * 构造ShellDBCheckControlHelper实例
     */
    private ShellDBCheckControlHelper() {
    }

    /**
     * 构造名称编辑控件（名称为空时自动生成）。
     *
     * @param check 检查约束
     * @return 名称编辑控件
     */
    public static ClearableTextField nameControl(DBCheck check) {
        ClearableTextField textField = new ClearableTextField();
        textField.setPromptText(I18nHelper.pleaseInputName());
        if (StringUtil.isEmpty(check.getName())) {
            check.setName(DBUtil.genCheckName());
        }
        textField.addTextChangeListener((observable, oldValue, newValue) -> check.setName(newValue));
        textField.setText(check.getName());
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造名称编辑控件（不自动生成名称，可标记变更）。
     *
     * @param check       检查约束
     * @param markChanged 编辑后是否标记为已变更
     * @return 名称编辑控件
     */
    public static ClearableTextField nameControl(DBCheck check, boolean markChanged) {
        ClearableTextField textField = new ClearableTextField();
        textField.setText(check.getName());
        textField.setPromptText(I18nHelper.pleaseInputName());
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            check.setName(newValue);
            if (markChanged) {
                check.setChanged(true);
            }
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造子语句编辑控件。
     *
     * @param check 检查约束
     * @return 子语句编辑控件
     */
    public static ClearableTextField clauseControl(DBCheck check) {
        ClearableTextField textField = new ClearableTextField();
        textField.setPromptText(I18nHelper.pleaseInputName());
        textField.addTextChangeListener((observable, oldValue, newValue) -> check.setClause(newValue));
        textField.setText(check.getClause());
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造子语句编辑控件（自定义占位提示，可标记变更）。
     *
     * @param check       检查约束
     * @param promptText  占位提示
     * @param markChanged 编辑后是否标记为已变更
     * @return 子语句编辑控件
     */
    public static ClearableTextField clauseControl(DBCheck check, String promptText, boolean markChanged) {
        ClearableTextField textField = new ClearableTextField();
        textField.setText(check.getClause());
        textField.setPromptText(promptText);
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            check.setClause(newValue);
            if (markChanged) {
                check.setChanged(true);
            }
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 将检查约束转换为检查约束编辑控件。
     *
     * @param check   检查约束
     * @param creator 控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 检查约束编辑控件
     */
    public static <M extends DBCheck, C extends DBCheck & ObjectCopier<M>> C of(M check, Supplier<C> creator) {
        C control = creator.get();
        control.copy(check);
        return control;
    }

    /**
     * 将检查约束列表转换为检查约束编辑控件列表。
     *
     * @param checks  检查约束列表
     * @param creator 控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 检查约束编辑控件列表
     */
    public static <M extends DBCheck, C extends DBCheck & ObjectCopier<M>> List<C> of(List<M> checks, Supplier<C> creator) {
        List<C> controls = new ArrayList<>();
        if (checks != null) {
            for (M check : checks) {
                controls.add(of(check, creator));
            }
        }
        return controls;
    }
}
