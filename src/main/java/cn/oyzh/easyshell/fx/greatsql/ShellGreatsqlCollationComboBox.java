package cn.oyzh.easyshell.fx.greatsql;
import java.util.Locale;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * GreatSQL排序规则下拉框
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellGreatsqlCollationComboBox extends FXComboBox<String> {

    /**
     * 根据字符集初始化排序规则列表
     *
     * @param charset 字符集
     * @param client  GreatSQL客户端
     */
    public void init(String charset, ShellGreatsqlClient client) {
        if (charset == null) {
            return;
        }
        String aCharset = this.getProp("charset");
        if (!StringUtil.equalsIgnoreCase(charset, aCharset)) {
            this.setProp("charset", charset);
            this.clearItems();
            for (String collation : client.collation(charset)) {
                this.addItem(collation.toUpperCase(Locale.ROOT));
            }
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
