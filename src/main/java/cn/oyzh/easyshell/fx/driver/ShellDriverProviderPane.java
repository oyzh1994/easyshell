package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.driver.ShellJdbcDriverDefaults;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.plus.gui.svg.glyph.RefreshSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.SettingSVGGlyph;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import javafx.geometry.Insets;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.geometry.Pos;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * 数据库连接表单中的 JDBC Provider 选择控件。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverProviderPane extends FXVBox {

    private final FXComboBox<ProviderSelection> combo = new FXComboBox<>();

    private final FXLabel emptyLabel = new FXLabel();

    private String type;

    /**
     * 扩展协议模式：只保留「自动」一项，版本由驱动注册表统一解析。
     */
    private boolean protocolMode;

    /**
     * 驱动选择变化回调，仅在用户切换驱动时触发。
     */
    private Consumer<ProviderSelection> selectionChangedHandler;

    /**
     * 是否正在程序化选中（回显/刷新），避免把回显误当成用户切换。
     */
    private boolean selecting;

    /**
     * FXML 里用 {@code protocol="..."} 指定协议，设置后进入扩展协议模式。
     */
    private final StringProperty protocol = new SimpleStringProperty(this, "protocol");

    /**
     * 协议属性。
     *
     * @return 协议属性
     */
    public StringProperty protocolProperty() {
        return this.protocol;
    }

    /**
     * 协议标识。
     *
     * @return 协议标识
     */
    public String getProtocol() {
        return this.protocol.get();
    }

    /**
     * 构造ShellDriverProviderPane实例
     */
    public ShellDriverProviderPane() {
        this.setSpacing(10);
        this.setPadding(new Insets(16, 20, 16, 20));

        FXLabel title = new FXLabel(ShellI18nHelper.driver());
        title.addClass("driver-field-label");
        this.combo.setMaxWidth(Double.MAX_VALUE);
        this.combo.setMinHeight(30);
        this.combo.setPrefHeight(30);
        this.combo.setMaxHeight(30);
        this.combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(ProviderSelection selection) {
                if (selection == null) {
                    return "";
                }
                if (selection.isAuto()) {
                    // 通用 JDBC 兼容模式不绑定具体驱动，由 URL 运行期解析驱动
                    if (ShellPrototype.JDBC.equalsIgnoreCase(ShellDriverProviderPane.this.type)) {
                        return ShellI18nHelper.driverAuto();
                    }
                    String version = ShellDriverProviderPane.this.protocolMode
                            ? ShellDriverProviderPane.this.protocolAutoVersion()
                            : ShellDriverProviderPane.this.autoVersion();
                    return ShellI18nHelper.driverAuto() + "  ·  "
                            + ShellI18nHelper.driverVersion() + " " + version;
                }
                String source = selection.version().isLocal() ? "local" : "remote";
                return selection.driver().displayName() + "  ·  "
                        + selection.version().displayVersion() + "  ·  "
                        + ShellI18nHelper.driverSource(source);
            }

            @Override
            public ProviderSelection fromString(String string) {
                return null;
            }
        });
        this.emptyLabel.addClass("driver-subtitle");
        this.emptyLabel.setWrapText(true);

        FXHBox actions = new FXHBox();
        actions.setSpacing(8);
        actions.setAlignment(Pos.CENTER_LEFT);
        FXButton manage = new FXButton(ShellI18nHelper.driverManage());
        manage.setGraphic(new SettingSVGGlyph());
        manage.addClass("driver-button");
        manage.setMinHeight(30);
        manage.setPrefHeight(30);
        manage.setMaxHeight(30);
        // 跳转到驱动管理时带上当前类型，管理页直接填进搜索框，不用再找一遍
        manage.setOnAction(event -> ShellViewFactory.driver(this.driverKeyword()));
        FXButton refresh = new FXButton(ShellI18nHelper.driverRefresh());
        refresh.setGraphic(new RefreshSVGGlyph());
        refresh.addClass("driver-button");
        refresh.setMinHeight(30);
        refresh.setPrefHeight(30);
        refresh.setMaxHeight(30);
        refresh.setOnAction(event -> this.reload());
        actions.getChildren().addAll(manage, refresh);

        this.getChildren().addAll(title, this.combo, this.emptyLabel, actions);
        this.combo.setDisable(true);
        this.combo.selectedItemChanged((observable, oldValue, newValue) -> {
            if (this.selecting || newValue == null || this.selectionChangedHandler == null) {
                return;
            }
            this.selectionChangedHandler.accept(newValue);
        });
        // FXML 的 protocol 属性走 JavaFX 属性赋值，不经过 setProtocol 方法
        this.protocol.addListener((observable, oldValue, value) -> this.enterProtocolMode(value));
    }

    /**
     * 设置类型
     *
     * @param type 类型
     */
    public void setType(String type) {
        this.protocolMode = false;
        this.type = type == null ? "" : type.toUpperCase(Locale.ROOT);
        this.reload();
    }

    /**
     * 设置为扩展协议模式：只显示「自动」，不提供指定版本。
     *
     * <p>协议驱动的类库接在应用类路径上，一个 JVM 只接得下一套，连接侧选版本没有意义；
     * 要换版本去驱动列表设默认并重启。这里只把当前会用的版本展示出来。</p>
     *
     * @param protocol 协议标识
     */
    public void setProtocol(String protocol) {
        this.protocol.set(protocol);
    }

    /**
     * 进入扩展协议模式。
     *
     * @param protocol 协议标识
     */
    private void enterProtocolMode(String protocol) {
        this.protocolMode = true;
        this.type = protocol == null ? "" : protocol.toLowerCase(Locale.ROOT);
        this.reload();
    }

    /**
     * 执行configure处理
     *
     * @param type 类型
     * @param connect 参数
     */
    public void configure(String type, ShellConnect connect) {
        this.setType(type);
        if (connect != null) {
            this.select(ShellDBProviderConfig.driverId(connect),
                    ShellDBProviderConfig.driverVersion(connect),
                    ShellDBProviderConfig.driverSource(connect));
        }
    }

    /**
     * 设置驱动选择变化回调：用户切换驱动时触发，程序化回显不会触发。
     *
     * @param handler 回调
     */
    public void setOnSelectionChanged(Consumer<ProviderSelection> handler) {
        this.selectionChangedHandler = handler;
    }

    /**
     * 当前选中的驱动，自动选择时为 null。
     *
     * @return 驱动
     */
    public JdbcDriver selectedDriver() {
        ProviderSelection selection = this.combo.value();
        return selection == null || selection.isAuto() ? null : selection.driver();
    }

    /**
     * 查询
     *
     * @param driverId driver标识
     * @param version 版本
     * @param source 来源
     */
    public void select(String driverId, String version, String source) {
        if (this.protocolMode) {
            this.selectAuto();
            return;
        }
        // 没选过、或选过的版本后来被移除，都回到自动选择
        if (StringUtil.isBlank(driverId)) {
            this.selectAuto();
            return;
        }
        this.selecting = true;
        try {
            for (ProviderSelection selection : this.combo.getItems()) {
                if (selection.isAuto()) {
                    continue;
                }
                if (driverId.equals(selection.driver().getId())
                        && (StringUtil.isBlank(version)
                        || version.equals(selection.version().getVersion()))
                        && (StringUtil.isBlank(source)
                        || source.equals(selection.version().getSource()))) {
                    this.combo.value(selection);
                    return;
                }
            }
        } finally {
            this.selecting = false;
        }
        this.selectAuto();
    }

    /**
     * 选中自动选择。
     */
    private void selectAuto() {
        this.selecting = true;
        try {
            for (ProviderSelection selection : this.combo.getItems()) {
                if (selection.isAuto()) {
                    this.combo.value(selection);
                    return;
                }
            }
        } finally {
            this.selecting = false;
        }
    }

    /**
     * JDBC 自动选择使用的版本，与连接构建共用同一条回落链。
     *
     * @return 版本号
     */
    private String autoVersion() {
        ShellJdbcDriverDefaults.Resolved resolved = ShellJdbcDriverDefaults.resolve(this.type);
        return resolved == null ? "--" : resolved.version().getVersion();
    }

    /**
     * 扩展协议自动选择使用的版本：默认版本 → 清单声明版本 → 已装最高版本。
     *
     * @return 版本号
     */
    private String protocolAutoVersion() {
        String version = ShellProtocolDriverRegistry.INSTANCE.activeVersion(this.type);
        return StringUtil.isBlank(version) ? "--" : version;
    }

    /**
     * 扩展协议是否装过驱动。
     *
     * <p>协议面板的下拉框永远只有「自动」一项，不能拿项数当安装状态；
     * 装过任意版本（哪怕不是清单要求的版本）都不该再提示未安装。</p>
     *
     * @return 装过返回 true
     */
    protected boolean protocolDriverInstalled() {
        return ShellProtocolDriverRegistry.INSTANCE.installed(this.type);
    }

    /**
     * 驱动管理页搜索框要预填的关键字：JDBC 是数据库类型，扩展协议是协议标识。
     *
     * @return 搜索关键字
     */
    private String driverKeyword() {
        return this.protocolMode
                ? ShellProtocolDriverRegistry.protocolOf(this.type)
                : this.type;
    }

    /**
     * 应用To
     *
     * @param connect 参数
     */
    public void applyTo(ShellConnect connect) {
        if (connect == null) {
            return;
        }
        if (this.protocolMode) {
            // 扩展协议不写 JDBC 的 driverId/version：版本由注册表按默认记录统一解析
            ShellDBProviderConfig.select(connect, null, null, null);
            return;
        }
        ProviderSelection selection = this.combo.value();
        if (selection == null || selection.isAuto()) {
            // 自动选择不写死版本：运行期按 type 取清单要求的版本，
            // 这样驱动升级后不用回头改每一条连接
            ShellDBProviderConfig.select(connect, null, null, null);
            return;
        }
        ShellDBProviderConfig.select(connect, selection.driver().getId(),
                selection.version().getVersion(), selection.version().getSource());
    }

    /**
     * 重新加载
     */
    public void reload() {
        ProviderSelection selected = this.combo.value();
        List<ProviderSelection> items = new ArrayList<>();
        items.add(ProviderSelection.AUTO);
        if (!this.protocolMode && StringUtil.isNotBlank(this.type)) {
            // 通用 JDBC 模式不绑定具体数据库类型：任意已安装的 JDBC 驱动（含 JDBC 模板驱动）
            // 都可以用来建立连接，列表里全部展示，由用户按 URL 选择
            boolean genericJdbc = ShellPrototype.JDBC.equalsIgnoreCase(this.type);
            for (JdbcDriver driver : ShellJdbcDriverContext.MANAGER.list()) {
                if (!genericJdbc && !this.type.equalsIgnoreCase(driver.getType())) {
                    continue;
                }
                for (JdbcDriverVersion version : driver.getVersions()) {
                    if (version.isInstalled()) {
                        items.add(new ProviderSelection(driver, version));
                    }
                }
            }
        }
        items.sort(Comparator.comparing((ProviderSelection selection) -> selection.isAuto() ? 0 : 1)
                .thenComparing(selection -> selection.isAuto() ? ""
                        : selection.driver().displayName(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(selection -> selection.isAuto() ? ""
                        : selection.version().getVersion(), Comparator.nullsLast(String::compareTo))
                .thenComparing(selection -> selection.isAuto() ? ""
                        : selection.version().getSource(), Comparator.nullsLast(String::compareTo)));
        this.combo.getItems().setAll(items);
        this.combo.setDisable(false);
        // 协议模式只有「自动」一项，项数不能代表安装状态；这里按驱动目录判断，
        // 避免装了 3.4.14 却提示「驱动尚未安装：zookeeper」
        boolean empty = this.protocolMode ? !this.protocolDriverInstalled() : items.size() <= 1;
        this.emptyLabel.setVisible(empty);
        this.emptyLabel.setManaged(empty);
        this.emptyLabel.setText(empty
                ? ShellI18nHelper.driverNotInstalled(this.type) : "");
        if (selected != null) {
            if (selected.isAuto()) {
                this.selectAuto();
            } else {
                this.select(selected.driver().getId(),
                        selected.version().getVersion(), selected.version().getSource());
            }
        }
        if (this.combo.value() == null) {
            this.selectAuto();
        }
    }

    /**
     * Provider 选择结果。
     *
     * <p>{@link #AUTO} 表示跟随清单声明的版本，不写死具体驱动与版本。</p>
     *
     * @param driver  驱动，自动选择为 null
     * @param version 版本，自动选择为 null
     */
    public record ProviderSelection(JdbcDriver driver, JdbcDriverVersion version) {

        /**
         * 自动选择。
         */
        public static final ProviderSelection AUTO = new ProviderSelection(null, null);

        /**
         * 是否自动选择。
         *
         * @return 自动选择返回 true
         */
        public boolean isAuto() {
            return this.driver == null || this.version == null;
        }
    }
}
