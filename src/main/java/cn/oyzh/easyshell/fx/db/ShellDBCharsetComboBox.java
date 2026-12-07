package cn.oyzh.easyshell.fx.db;
import java.util.Locale;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * 字符集下拉选择框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBCharsetComboBox extends FXComboBox<String> {

    /**
     * 初始化字符集下拉选项
     *
     * @param client 客户端
     */
    public void init(DBClient client) {
        this.clearItems();
        // 空数据
        this.addItem("");
        // 正常数据
        for (String charset : client.charsets()) {
            this.addItem(charset.toUpperCase(Locale.ROOT));
        }
    }

    @Override
    public void select(String obj) {
        if (obj != null) {
            super.select(obj.toUpperCase(Locale.ROOT));
        } else {
            super.clearSelection();
        }
    }
}
