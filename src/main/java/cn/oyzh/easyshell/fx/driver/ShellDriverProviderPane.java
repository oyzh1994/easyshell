package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.gui.svg.glyph.RefreshSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.SettingSVGGlyph;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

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
        manage.setOnAction(event -> ShellViewFactory.driver());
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
    }

    /**
     * 设置类型
     *
     * @param type 类型
     */
    public void setType(String type) {
        this.type = type == null ? "" : type.toUpperCase(Locale.ROOT);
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
     * 查询
     *
     * @param driverId driver标识
     * @param version 版本
     * @param source 来源
     */
    public void select(String driverId, String version, String source) {
        if (StringUtil.isBlank(driverId)) {
            return;
        }
        for (ProviderSelection selection : this.combo.getItems()) {
            if (driverId.equals(selection.driver().getId())
                    && (StringUtil.isBlank(version)
                    || version.equals(selection.version().getVersion()))
                    && (StringUtil.isBlank(source)
                    || source.equals(selection.version().getSource()))) {
                this.combo.value(selection);
                return;
            }
        }
    }

    /**
     * 应用To
     *
     * @param connect 参数
     */
    public void applyTo(ShellConnect connect) {
        ProviderSelection selection = this.combo.value();
        if (connect == null || selection == null) {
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
        if (StringUtil.isNotBlank(this.type)) {
            for (JdbcDriver driver : ShellJdbcDriverContext.MANAGER.list()) {
                if (!this.type.equalsIgnoreCase(driver.getType())) {
                    continue;
                }
                for (JdbcDriverVersion version : driver.getVersions()) {
                    if (version.isInstalled()) {
                        items.add(new ProviderSelection(driver, version));
                    }
                }
            }
        }
        items.sort(Comparator.comparing((ProviderSelection selection) ->
                        selection.driver().displayName(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(selection -> selection.version().getVersion(),
                        Comparator.nullsLast(String::compareTo))
                .thenComparing(selection -> selection.version().getSource(),
                        Comparator.nullsLast(String::compareTo)));
        this.combo.getItems().setAll(items);
        this.combo.setDisable(items.isEmpty());
        this.emptyLabel.setVisible(items.isEmpty());
        this.emptyLabel.setManaged(items.isEmpty());
        this.emptyLabel.setText(items.isEmpty()
                ? ShellI18nHelper.driverNotInstalled(this.type) : "");
        if (selected != null) {
            this.select(selected.driver().getId(),
                    selected.version().getVersion(), selected.version().getSource());
        }
        if (this.combo.value() == null && !items.isEmpty()) {
            this.combo.value(items.get(0));
        }
    }

    public record ProviderSelection(JdbcDriver driver, JdbcDriverVersion version) {
    }
}
