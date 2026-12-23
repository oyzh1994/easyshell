package cn.oyzh.easyshell.fx.driver;

import cn.oyzh.fx.plus.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.chooser.FileChooserMode;
import cn.oyzh.fx.plus.chooser.FileChooserOption;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import cn.oyzh.i18n.I18nHelper;

import java.io.File;
import java.util.List;

/**
 * 驱动文件选择输入框：可选择一个 jar，也可选包含多个 jar 的目录。
 * <p>
 * 默认使用「混合 + 单选」模式一次选完，不再弹出“文件 / 文件夹”二级菜单。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDriverPathField extends ChooseTextField {

    /**
     * 选择器模式：默认混合（文件和目录都可以选），单选
     */
    private FileChooserMode mode = FileChooserMode.MIXED;

    @Override
    public void initNode() {
        super.initNode();
        this.setEditable(true);
        this.setAction(this::choose);
    }

    /**
     * 设置选择器模式。
     *
     * @param mode 选择模式，为空时回退到混合模式
     */
    public void setMode(FileChooserMode mode) {
        this.mode = mode == null ? FileChooserMode.MIXED : mode;
    }

    /**
     * 执行choose处理：混合 + 单选，一次完成选择。
     */
    private void choose() {
        // 普通“选择文件”入口默认 FILE + 单选；这里显式指定 MIXED + 单选，兼容 jar 与 jar 目录
        FileChooserOption option = new FileChooserOption(this.mode)
                .setTitle(I18nHelper.chooseFileOrDir())
                .setMultiple(false)
                .setFilters(List.of(new FileExtensionFilter("JAR", "*.jar")));
        File file = FXChooserHelper.showSingle(option, this.getWindow());
        if (file != null) {
            this.setText(file.getAbsolutePath());
        }
    }
}
