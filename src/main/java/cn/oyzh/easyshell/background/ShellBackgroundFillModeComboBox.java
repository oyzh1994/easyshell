package cn.oyzh.easyshell.background;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.converter.SimpleStringConverter;

/**
 * 主窗口背景图片填充模式选择框。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellBackgroundFillModeComboBox extends FXComboBox<ShellBackgroundFillMode> {

    @Override
    public void initNode() {
        this.setConverter(new SimpleStringConverter<>() {
            @Override
            public String toString(ShellBackgroundFillMode mode) {
                return mode == null ? "" : mode.displayName();
            }
        });
        this.addItem(ShellBackgroundFillMode.STRETCH);
        this.addItem(ShellBackgroundFillMode.FIT);
        this.addItem(ShellBackgroundFillMode.CENTER);
        this.addItem(ShellBackgroundFillMode.TILE);
        super.initNode();
    }

    /**
     * 选中填充模式
     *
     * @param mode 填充模式
     */
    public void selectMode(ShellBackgroundFillMode mode) {
        this.select(mode == null ? ShellBackgroundFillMode.FIT : mode);
    }
}
