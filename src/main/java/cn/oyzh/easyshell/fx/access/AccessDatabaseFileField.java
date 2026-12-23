package cn.oyzh.easyshell.fx.access;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;

import java.io.File;

/**
 * Access 数据库文件路径选择框。
 * <p>
 * 仅支持 .accdb / .mdb 文件；新建文件时也要求具备 Access 扩展名，
 * 以便按扩展名决定 {@code newDatabaseVersion}（.mdb → V2003，其余 → V2010）。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class AccessDatabaseFileField extends ChooseTextField {

    @Override
    public void initNode() {
        super.initNode();
        this.setEditable(true);
        this.setAction(this::selectDatabaseFile);
    }

    /**
     * 选择数据库文件。
     */
    public void selectDatabaseFile() {
        File file = FXChooserHelper.choose(ShellI18nHelper.shellAccessOpenFileTitle(),
                new FileExtensionFilter("Access", "*.accdb", "*.mdb"), this.getWindow());
        if (file != null) {
            this.setText(file.getAbsolutePath());
            this.setTipText(file.getAbsolutePath());
        }
    }
}
