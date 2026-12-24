package cn.oyzh.easyshell.fx.duckdb;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.ChooseTextField;
import cn.oyzh.fx.plus.chooser.FileExtensionFilter;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;

import java.io.File;

/**
 * DuckDB 数据库文件路径选择框。
 * <p>
 * 仅支持 .duckdb / .ddb / .db 文件；文件不存在时由连接参数决定是否自动创建。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DuckdbDatabaseFileField extends ChooseTextField {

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
        File file = FXChooserHelper.choose(ShellI18nHelper.shellDuckdbOpenFileTitle(),
                new FileExtensionFilter("DuckDB", "*.duckdb", "*.ddb", "*.db"), this.getWindow());
        if (file != null) {
            this.setText(file.getAbsolutePath());
            this.setTipText(file.getAbsolutePath());
        }
    }
}