package cn.oyzh.easyshell.fx.derby;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;

import java.io.File;

/**
 * Derby 数据库文件路径选择框。
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class DerbyDatabaseFileField extends ChooseTextField {

    @Override
    public void initNode() {
        super.initNode();
        this.setEditable(true);
        this.setAction(this::selectDatabaseFile);
    }

    /**
     * 选择 Derby 数据库目录。嵌入模式下每个数据库对应一个目录。
     */
    public void selectDatabaseFile() {
        File file = FXChooserHelper.chooseFolder(ShellI18nHelper.shellDerbyOpenFileTitle(), this.getWindow());
        if (file != null) {
            this.setText(file.getAbsolutePath());
            this.setTipText(file.getAbsolutePath());
        }
    }
}
