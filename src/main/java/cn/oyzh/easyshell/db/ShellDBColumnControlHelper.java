package cn.oyzh.easyshell.db;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 字段编辑控件公共构造器。
 * <p>
 * 各方言的表设计字段控件只负责声明自己的字段类型，具体控件的创建、绑定与布局统一在此处理，
 * 存在差异的部分通过参数表达，不再由各方言各写一份。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBColumnControlHelper {

    /**
     * 控件默认宽度
     */
    private static final String FLEX_WIDTH = "100% - 12";

    /**
     * 构造ShellDBColumnControlHelper实例
     */
    private ShellDBColumnControlHelper() {
    }

    /**
     * 构造名称编辑控件（不标记变更）。
     *
     * @param column 字段
     * @return 名称编辑控件
     */
    public static ClearableTextField nameControl(DBColumn column) {
        return nameControl(column, false);
    }

    /**
     * 构造名称编辑控件。
     *
     * @param column      字段
     * @param markChanged 编辑后是否标记为已变更（H2、SQLite 的设计页需要）
     * @return 名称编辑控件
     */
    public static ClearableTextField nameControl(DBColumn column, boolean markChanged) {
        ClearableTextField textField = new ClearableTextField();
        textField.setPromptText(I18nHelper.pleaseInputName());
        textField.setText(column.getName());
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            column.setName(newValue);
            markChanged(column, markChanged);
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造注释编辑控件（不标记变更）。
     *
     * @param column 字段
     * @return 注释编辑控件
     */
    public static ClearableTextField commentControl(DBColumn column) {
        return commentControl(column, false);
    }

    /**
     * 构造注释编辑控件。
     *
     * @param column      字段
     * @param markChanged 编辑后是否标记为已变更
     * @return 注释编辑控件
     */
    public static ClearableTextField commentControl(DBColumn column, boolean markChanged) {
        ClearableTextField textField = new ClearableTextField();
        textField.setPromptText(I18nHelper.pleaseInputComment());
        textField.setFlexWidth(FLEX_WIDTH);
        textField.setText(column.getComment());
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            column.setComment(newValue);
            markChanged(column, markChanged);
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造长度编辑控件（支持长度的字段自动带出建议长度）。
     *
     * @param column 字段
     * @return 长度编辑控件
     */
    public static NumberTextField sizeControl(DBColumn column) {
        return sizeControl(column, null, true, false);
    }

    /**
     * 构造长度编辑控件（支持长度的字段自动带出建议长度，并显示占位提示）。
     *
     * @param column     字段
     * @param promptText 占位提示
     * @return 长度编辑控件
     */
    public static NumberTextField sizeControl(DBColumn column, String promptText) {
        return sizeControl(column, promptText, true, false);
    }

    /**
     * 构造长度编辑控件。
     *
     * @param column      字段
     * @param promptText  占位提示，为空则不设置
     * @param suggestSize 是否在字段新建时带出建议长度
     * @param markChanged 编辑后是否标记为已变更
     * @return 长度编辑控件
     */
    public static NumberTextField sizeControl(DBColumn column, String promptText, boolean suggestSize, boolean markChanged) {
        NumberTextField textField = new NumberTextField();
        if (promptText != null) {
            textField.setPromptText(promptText);
        }
        textField.setFlexWidth(FLEX_WIDTH);
        TableViewUtil.rowOnCtrlS(textField);
        if (column.getSize() != null) {
            textField.setValue(column.getSize());
        } else if (suggestSize && column.supportSize() && column.isCreated() && column.suggestSize() != null) {
            Integer suggestValue = column.suggestSize();
            textField.setValue(suggestValue);
            column.setSize(suggestValue);
        }
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            column.setSize(textField.getIntValue());
            markChanged(column, markChanged);
        });
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造小数位编辑控件。
     *
     * @param column 字段
     * @return 小数位编辑控件
     */
    public static NumberTextField digitsControl(DBColumn column) {
        return digitsControl(column, null, false, false);
    }

    /**
     * 构造小数位编辑控件（显示占位提示）。
     *
     * @param column     字段
     * @param promptText 占位提示
     * @return 小数位编辑控件
     */
    public static NumberTextField digitsControl(DBColumn column, String promptText) {
        return digitsControl(column, promptText, false, false);
    }

    /**
     * 构造小数位编辑控件。
     *
     * @param column      字段
     * @param promptText  占位提示，为空则不设置
     * @param onlyNotNull 是否仅在已有值时才回填
     * @param markChanged 编辑后是否标记为已变更
     * @return 小数位编辑控件
     */
    public static NumberTextField digitsControl(DBColumn column, String promptText, boolean onlyNotNull, boolean markChanged) {
        NumberTextField textField = new NumberTextField();
        if (promptText != null) {
            textField.setPromptText(promptText);
        }
        textField.setFlexWidth(FLEX_WIDTH);
        if (!onlyNotNull || column.getDigits() != null) {
            textField.setValue(column.getDigits());
        }
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            column.setDigits(textField.getIntValue());
            markChanged(column, markChanged);
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 类型变更后补齐长度。
     *
     * <p>字符串/二进制类型必须带长度，否则会拼出 `VARCHAR` 这种非法定义；
     * 新建字段和已存在字段改类型都要补，不能只在新建时补。</p>
     *
     * @param column 字段
     */
    private static void applySuggestSize(DBColumn column) {
        if (column.getSize() != null || !column.supportSize()) {
            return;
        }
        Integer suggestSize = column.suggestSize();
        if (suggestSize != null) {
            column.setSize(suggestSize);
        }
    }

    /**
     * 构造类型选择控件。
     *
     * @param column  字段
     * @param dialect 数据库方言
     * @return 类型选择控件
     */
    public static DBFiledTypeComboBox typeControl(DBColumn column, DBDialect dialect) {
        DBFiledTypeComboBox comboBox = new DBFiledTypeComboBox();
        comboBox.setDialect(dialect);
        // 先回填初始类型，再挂监听：初始回填不是用户编辑。
        // 若先挂监听，INT 这类带建议长度的类型会在回填时被补上长度（如 11），
        // 字段一进设计页就被标记为已变更。
        comboBox.selectFirstIfNull(column.getType());
        if (StringUtil.isBlank(column.getType())) {
            column.setType(comboBox.getSelectedItem());
            if (column.isCreated()) {
                applySuggestSize(column);
            }
        }
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            column.setType(newValue);
            applySuggestSize(column);
        });
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 构造类型选择控件（空类型回填默认类型，并标记变更）。
     *
     * @param column      字段
     * @param dialect     数据库方言
     * @param defaultType 默认类型
     * @param markChanged 编辑后是否标记为已变更
     * @return 类型选择控件
     */
    public static DBFiledTypeComboBox typeControl(DBColumn column, DBDialect dialect, String defaultType, boolean markChanged) {
        return typeControl(column, dialect, defaultType, markChanged, true);
    }

    /**
     * 构造类型选择控件（空类型回填默认类型，并标记变更）。
     *
     * @param column      字段
     * @param dialect     数据库方言
     * @param defaultType 默认类型
     * @param markChanged 编辑后是否标记为已变更
     * @param upperCase   是否统一大写展示，大小写敏感类型可关闭
     * @return 类型选择控件
     */
    public static DBFiledTypeComboBox typeControl(DBColumn column, DBDialect dialect, String defaultType,
                                                  boolean markChanged, boolean upperCase) {
        DBFiledTypeComboBox comboBox = new DBFiledTypeComboBox();
        if (!upperCase) {
            comboBox.setConverter(new StringConverter<>() {
                @Override
                public String toString(String item) {
                    return item == null ? "" : item;
                }

                @Override
                public String fromString(String text) {
                    return text;
                }
            });
        }
        comboBox.setDialect(dialect);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            column.setType(newValue);
            applySuggestSize(column);
            markChanged(column, markChanged);
        });
        String typeValue = StringUtil.blankToDefault(column.getType(), defaultType);
        String type = upperCase ? typeValue.toUpperCase(Locale.ROOT) : typeValue;
        comboBox.setIgnoreChanged(true);
        try {
            if (StringUtil.isBlank(column.getType())) {
                column.setType(type);
                if (column.isCreated()) {
                    applySuggestSize(column);
                }
            }
            if (comboBox.getItems().stream().noneMatch(item -> StringUtil.equalsIgnoreCase(item, type))) {
                comboBox.getItems().add(0, type);
            }
            comboBox.selectFirstIfNull(type);
        } finally {
            comboBox.setIgnoreChanged(false);
        }
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 构造是否可为空选择控件。
     *
     * @param column 字段
     * @return 是否可为空选择控件
     */
    public static FXCheckBox nullableControl(DBColumn column) {
        return nullableControl(column, false);
    }

    /**
     * 构造是否可为空选择控件（主键变更时自动取消可空）。
     *
     * @param column      字段
     * @param markChanged 编辑后是否标记为已变更
     * @return 是否可为空选择控件
     */
    public static FXCheckBox nullableControl(DBColumn column, boolean markChanged) {
        FXCheckBox checkBox = new FXCheckBox();
        checkBox.setSelected(column.isNullable());
        checkBox.selectedChanged((observable, oldValue, newValue) -> {
            column.setNullable(newValue);
            markChanged(column, markChanged);
        });
        column.primaryKeyProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                checkBox.setSelected(false);
            }
        });
        TableViewUtil.rowOnCtrlS(checkBox);
        TableViewUtil.selectRowOnMouseClicked(checkBox);
        return checkBox;
    }

    /**
     * 构造主键选择控件。
     *
     * @param column 字段
     * @return 主键选择控件
     */
    public static FXCheckBox primaryKeyControl(DBColumn column) {
        return primaryKeyControl(column, false);
    }

    /**
     * 构造主键选择控件。
     *
     * @param column      字段
     * @param markChanged 编辑后是否标记为已变更
     * @return 主键选择控件
     */
    public static FXCheckBox primaryKeyControl(DBColumn column, boolean markChanged) {
        FXCheckBox checkBox = new FXCheckBox();
        checkBox.setSelected(column.isPrimaryKey());
        checkBox.selectedChanged((observable, oldValue, newValue) -> {
            column.setPrimaryKey(newValue);
            markChanged(column, markChanged);
        });
        TableViewUtil.rowOnCtrlS(checkBox);
        TableViewUtil.selectRowOnMouseClicked(checkBox);
        return checkBox;
    }

    /**
     * 构造唯一约束选择控件。
     * <p>
     * 唯一约束不是所有字段模型都具备的属性，由调用方提供读写方法。
     *
     * @param column      字段
     * @param getter      唯一约束读取器
     * @param setter      唯一约束设置器
     * @param markChanged 编辑后是否标记为已变更
     * @return 唯一约束选择控件
     */
    public static FXCheckBox uniqueControl(DBColumn column, BooleanSupplier getter, Consumer<Boolean> setter, boolean markChanged) {
        FXCheckBox checkBox = new FXCheckBox();
        checkBox.setSelected(getter.getAsBoolean());
        checkBox.selectedChanged((observable, oldValue, newValue) -> {
            setter.accept(newValue);
            markChanged(column, markChanged);
        });
        TableViewUtil.rowOnCtrlS(checkBox);
        TableViewUtil.selectRowOnMouseClicked(checkBox);
        return checkBox;
    }

    /**
     * 将字段转换为字段编辑控件。
     *
     * @param column  字段
     * @param creator 控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 字段编辑控件
     */
    public static <M extends DBColumn, C extends DBColumn & ObjectCopier<M>> C of(M column, Supplier<C> creator) {
        C control = creator.get();
        control.copy(column);
        return control;
    }

    /**
     * 将字段列表转换为字段编辑控件列表。
     *
     * @param columns 字段列表
     * @param creator 控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 字段编辑控件列表
     */
    public static <M extends DBColumn, C extends DBColumn & ObjectCopier<M>> List<C> of(List<M> columns, Supplier<C> creator) {
        List<C> controls = new ArrayList<>();
        if (columns != null) {
            for (M column : columns) {
                controls.add(of(column, creator));
            }
        }
        return controls;
    }

    /**
     * 按需标记字段为已变更。
     *
     * @param column      字段
     * @param markChanged 是否标记
     */
    private static void markChanged(DBColumn column, boolean markChanged) {
        if (markChanged) {
            column.setChanged(true);
        }
    }
}
