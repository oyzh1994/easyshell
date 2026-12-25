package cn.oyzh.easyshell.fx.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.Locale;

/**
 * 通用排序规则下拉框
 * <p>排序规则列表由 {@link DBClient#collations(String)} 提供，供统一库页面复用。</p>
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellDBCollationComboBox extends FXComboBox<String> {

    /**
     * 根据字符集初始化排序规则列表
     *
     * @param charset 字符集
     * @param client  数据库客户端
     */
    public void init(String charset, DBClient client) {
        if (charset == null || client == null) {
            return;
        }
        String aCharset = this.getProp("charset");
        if (!StringUtil.equalsIgnoreCase(charset, aCharset)) {
            this.setProp("charset", charset);
            this.clearItems();
            for (String collation : client.collations(charset)) {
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