package cn.oyzh.easyshell.fx;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellMemoryUtil;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.control.Tooltip;

/**
 * 内存模式下拉框（0 标准，1 压缩，2 压缩加交换）。
 * 下拉列表选项及收起后的选中区在鼠标悬停时显示对应模式的具体说明。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellMemoryModeComboBox extends FXComboBox<String> {

    @Override
    public void initNode() {
        this.addItem(ShellI18nHelper.memoryModeStandard());
        this.addItem(ShellI18nHelper.memoryModeCompression());
        this.addItem(ShellI18nHelper.memoryModeCompressionSwap());
        this.setCellFactory(view -> new MemoryModeCell());
        super.initNode();
        this.setTooltip(new Tooltip(ShellMemoryUtil.tipForIndex(ShellMemoryUtil.STANDARD_MODE)));
        this.selectedItemChanged((observable, oldValue, newValue) -> {
            this.setTooltip(new Tooltip(tipForItem(newValue)));
        });
    }

    /**
     * 按选项文案获取对应 Tooltip 说明。
     *
     * @param item 选项文案
     * @return 模式说明
     */
    private static String tipForItem(String item) {
        if (item != null) {
            if (item.equals(ShellI18nHelper.memoryModeStandard())) {
                return ShellMemoryUtil.tipForIndex(ShellMemoryUtil.STANDARD_MODE);
            }
            if (item.equals(ShellI18nHelper.memoryModeCompression())) {
                return ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_MODE);
            }
        }
        return ShellMemoryUtil.tipForIndex(ShellMemoryUtil.COMPRESSION_SWAP_MODE);
    }

    /**
     * 下拉列表选项单元格，为每个选项设置独立 Tooltip。
     */
    static final class MemoryModeCell extends ListCell<String> {

        @Override
        protected void updateItem(String item, boolean empty) {
            super.updateItem(item, empty);
            this.setText(empty || item == null ? null : item);
            this.setTooltip(empty || item == null ? null : new Tooltip(tipForItem(item)));
        }
    }
}
