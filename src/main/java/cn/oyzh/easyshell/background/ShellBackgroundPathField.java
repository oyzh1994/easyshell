package cn.oyzh.easyshell.background;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.chooser.FileChooserMode;
import cn.oyzh.fx.plus.chooser.FileChooserOption;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;

import java.io.File;
import java.util.List;

/**
 * 主窗口背景图片选择输入框：可选择单张图片，也可选择包含图片的文件夹。
 * <p>
 * 选择文件夹时至少需要包含 1 张图片，否则拒绝选择并提示。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellBackgroundPathField extends ChooseTextField {

    @Override
    public void initNode() {
        super.initNode();
        this.setEditable(true);
        this.setAction(this::choose);
    }

    /**
     * 选择背景图片文件或图片文件夹
     */
    private void choose() {
        FileChooserOption option = new FileChooserOption(FileChooserMode.MIXED)
                .setTitle(I18nHelper.chooseFileOrDir())
                .setMultiple(false)
                .setFilters(List.of(new FileExtensionFilter(ShellI18nHelper.backgroundImageFilter(),
                        "*.jpg", "*.jpeg", "*.png", "*.gif", "*.bmp")));
        File file = FXChooserHelper.showSingle(option, this.getWindow());
        if (file == null) {
            return;
        }
        if (file.isDirectory()) {
            if (!ShellBackgroundImageUtil.hasImages(file)) {
                MessageBox.warn(ShellI18nHelper.backgroundFolderEmpty(), this.getWindow());
                return;
            }
        } else if (!ShellBackgroundImageUtil.isImageFile(file)) {
            MessageBox.warn(ShellI18nHelper.backgroundImageInvalid(), this.getWindow());
            return;
        }
        this.setText(file.getAbsolutePath());
    }
}
