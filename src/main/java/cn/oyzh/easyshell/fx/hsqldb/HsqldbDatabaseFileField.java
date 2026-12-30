package cn.oyzh.easyshell.fx.hsqldb;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;

import java.io.File;

/**
 * Hsqldb 数据库文件路径选择框。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbDatabaseFileField extends ChooseTextField {

    @Override
    public void initNode() {
        super.initNode();
        this.setEditable(true);
        this.setAction(this::selectDatabaseFile);
    }

    /**
     * 选择 Hsqldb 文件数据库脚本文件。实际文件名必须以 {@code .script} 结尾。
     */
    public void selectDatabaseFile() {
        File file = FXChooserHelper.choose(ShellI18nHelper.shellHsqldbOpenFileTitle(), this.getWindow());
        if (file != null) {
            this.setText(file.getAbsolutePath());
            this.setTipText(file.getAbsolutePath());
        }
    }
}
