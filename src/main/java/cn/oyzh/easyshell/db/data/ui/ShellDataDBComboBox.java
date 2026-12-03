package cn.oyzh.easyshell.db.data.ui;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.List;

/**
 * 数据库/模式选择框
 * <p>
 * 旧 Provider 专用库下拉框（ShellDBDatabaseComboBox 等）的公共实现，
 * 数据库列表由 {@link ShellDataAdapter} 提供。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDataDBComboBox extends FXComboBox<String> {

    /**
     * Provider适配器
     */
    private ShellDataAdapter adapter;

    /**
     * 初始化作用域列表
     *
     * @param adapter 适配器
     * @param client  客户端
     */
    public void init(ShellDataAdapter adapter, Object client) {
        this.init(adapter, client, null);
    }

    /**
     * 初始化作用域列表并选中指定作用域
     *
     * @param adapter      适配器
     * @param client       客户端
     * @param defaultScope 默认选中的作用域名称
     */
    public void init(ShellDataAdapter adapter, Object client, String defaultScope) {
        this.adapter = adapter;
        this.clearItems();
        List<String> scopes = adapter.scopes(client);
        if (CollectionUtil.isNotEmpty(scopes)) {
            this.setItem(scopes);
        }
        if (StringUtil.isNotBlank(defaultScope)) {
            this.select(defaultScope);
        }
    }

    /**
     * 获取适配器
     *
     * @return 适配器
     */
    public ShellDataAdapter getAdapter() {
        return adapter;
    }
}
