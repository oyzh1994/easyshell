package cn.oyzh.easyshell.db.data.ui;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

import java.util.List;

/**
 * 数据库/模式选择框
 * <p>
 * 旧 Provider 专用库下拉框（DBDatabaseComboBox 等）的公共实现，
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
        if (StringUtil.isBlank(defaultScope)) {
            // 单库结构（如 SQLite、Access）或候选项只有一个库/模式时，默认选中首项，减少手动选择负担
            if (CollectionUtil.isNotEmpty(scopes) && scopes.size() == 1) {
                this.select(scopes.get(0));
            }
            return;
        }
        // 登录用户与库中实际模式名可能大小写不一致（如 Oracle 用户 demo 对应模式 DEMO），
        // 按候选项忽略大小写匹配后再选中，避免未选中而回退到首个系统用户
        String target = defaultScope;
        if (CollectionUtil.isNotEmpty(scopes)) {
            for (String scope : scopes) {
                if (StringUtil.equalsIgnoreCase(scope, defaultScope)) {
                    target = scope;
                    break;
                }
            }
        }
        // 方言默认作用域未出现在候选中时补充为可选，保证仍按默认作用域加载对象
        if (!this.containsItem(target)) {
            this.addItem(target);
        }
        this.select(target);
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
