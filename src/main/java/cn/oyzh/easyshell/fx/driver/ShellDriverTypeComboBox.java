package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;
import cn.oyzh.fx.plus.converter.SimpleStringConverter;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入驱动的目标类型下拉框（可搜索 + 下拉选择）。
 *
 * <p>既包含数据库类型，也包含清单里声明的协议协议驱动（MongoDB、Redis、S3 等），
 * 这样导入本地 jar 时可以直接指定协议目标。</p>
 *
 * <p>原实现基于不可搜索的 FXComboBox，候选项较多时无法快速定位。现改为继承
 * {@link SelectTextFiled}，输入关键字即可过滤下拉列表。对外仍保留 {@link #value()}
 * 与 {@link #selectJdbc(String)}，controller 与既有测试无需改动。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverTypeComboBox extends SelectTextFiled<ShellDriverTypeChoice> {

    /**
     * 全部候选项（数据库类型 + 协议驱动）。输入过滤时从它派生子集，避免丢失原始列表。
     */
    private List<ShellDriverTypeChoice> allItems;

    // 原构造函数（基于 FXComboBox）整段保留；取代说明见下方 initNode。
    // public ShellDriverTypeComboBox() {
    //     List<ShellDriverTypeChoice> items = new ArrayList<>();
    //     for (String type : ShellJdbcDriverContext.SUPPORTED_TYPES) {
    //         items.add(new ShellDriverTypeChoice(ShellDriverTypeChoice.Kind.JDBC, type, type));
    //     }
    //     for (DriverPackage driverPackage : ShellProtocolDriverRegistry.INSTANCE.drivers()) {
    //         // 与数据库类型一致，下拉里只显示名称，不再拼「名称 · 协议」后缀
    //         items.add(new ShellDriverTypeChoice(ShellDriverTypeChoice.Kind.PROTOCOL,
    //                 driverPackage.getId(), driverPackage.displayName()));
    //     }
    //     if (!items.isEmpty()) {
    //         this.addItems(items.toArray(ShellDriverTypeChoice[]::new));
    //         this.value(items.getFirst());
    //     }
    // }

    /**
     * 输入文本变化时过滤候选项。
     */
    @Override
    protected boolean onTextChanged(String newValue) {
        if (!super.onTextChanged(newValue)) {
            return false;
        }
        // 初始化极早期（延迟任务先于 initNode 赋值）时忽略过滤
        if (this.allItems == null) {
            return true;
        }
        // 输入为空时恢复全部候选项
        if (StringUtil.isBlank(newValue)) {
            this.setItemList(this.allItems);
        } else {
            // 按显示文本过滤候选项
            List<ShellDriverTypeChoice> filtered = this.allItems.stream()
                    .filter(choice -> StringUtil.containsIgnoreCase(choice.label(), newValue))
                    .toList();
            this.setItemList(filtered);
            if (filtered.isEmpty()) {
                this.skin().hidePopup();
                return true;
            }
        }
        this.skin().showPopup();
        return true;
    }

    @Override
    public void initNode() {
        // 候选项构建逻辑沿用原构造函数，改由 setItemList 提供给可搜索下拉。
        List<ShellDriverTypeChoice> items = new ArrayList<>();
        for (String type : ShellJdbcDriverContext.SUPPORTED_TYPES) {
            items.add(new ShellDriverTypeChoice(ShellDriverTypeChoice.Kind.JDBC, type, type));
        }
        for (DriverPackage driverPackage : ShellProtocolDriverRegistry.INSTANCE.drivers()) {
            // 与数据库类型一致，下拉里只显示名称，不再拼「名称 · 协议」后缀
            items.add(new ShellDriverTypeChoice(ShellDriverTypeChoice.Kind.PROTOCOL,
                    driverPackage.getId(), driverPackage.displayName()));
        }
        this.allItems = items;
        // 候选项显示文本取 label（record 的 toString 虽已返回 label，这里显式声明更稳妥）
        this.skin().setConverter(new SimpleStringConverter<>() {
            @Override
            public String toString(ShellDriverTypeChoice choice) {
                return choice == null ? "" : choice.label();
            }
        });
        this.setItemList(items);
        // 默认选中第一项，与原下拉行为一致
        if (!items.isEmpty()) {
            this.selectItem(items.getFirst());
        }
        super.initNode();
    }

    /**
     * 获取当前选中项（兼容原 FXComboBox 的 value() 用法）。
     *
     * @return 当前选中项
     */
    public ShellDriverTypeChoice value() {
        return this.getSelectedItem();
    }

    /**
     * 按数据库类型选中对应选项。
     *
     * @param type 数据库类型
     */
    public void selectJdbc(String type) {
        if (type == null || this.allItems == null) {
            return;
        }
        // 原实现遍历 this.getItems()（FXComboBox 全量列表）；现改用缓存的 allItems，
        // 避免输入过滤后子集不含目标类型导致自动推断失效。
        for (ShellDriverTypeChoice item : this.allItems) {
            if (!item.isProtocol() && type.equalsIgnoreCase(item.value())) {
                this.selectItem(item);
                return;
            }
        }
    }
}
