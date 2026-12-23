package cn.oyzh.easyshell.db.data.ui;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;
import cn.oyzh.fx.plus.converter.SimpleStringConverter;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库/模式输入框，可搜索、可选择。
 * <p>
 * 数据传输第一步的来源库/目标库选择组件。候选库由 {@link ShellDataAdapter} 提供，
 * 输入关键字时按库名实时过滤（忽略大小写），从候选中选择后即为选中值。
 * 与同界面的 {@code ShellConnectTextField} 保持一致的交互。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDataDBTextField extends SelectTextFiled<String> {

    /**
     * Provider适配器
     */
    private ShellDataAdapter adapter;

    /**
     * 全部候选库/模式（未过滤）
     */
    private List<String> scopes = new ArrayList<>();

    /**
     * 按关键字过滤候选库。
     * <p>
     * 抽取为静态方法便于无 JavaFX 环境下单元测试。
     *
     * @param scopes  全部候选
     * @param keyword 输入关键字
     * @return 过滤后的候选（输入为空时返回全部）
     */
    public static List<String> filterScopes(List<String> scopes, String keyword) {
        if (CollectionUtil.isEmpty(scopes)) {
            return new ArrayList<>();
        }
        if (StringUtil.isBlank(keyword)) {
            return new ArrayList<>(scopes);
        }
        return scopes.stream()
                .filter(t -> t != null && StringUtil.containsIgnoreCase(t, keyword))
                .toList();
    }

    @Override
    protected boolean onTextChanged(String newValue) {
        if (!super.onTextChanged(newValue)) {
            return false;
        }
        // 按输入内容实时过滤候选
        List<String> newList = this.filterScopes(this.scopes, newValue);
        this.setItemList(newList);
        // 无匹配则隐藏弹窗
        if (newList.isEmpty()) {
            this.skin().hidePopup();
        } else {
            this.skin().showPopup();
        }
        return true;
    }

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
        List<String> list = adapter.scopes(client);
        List<String> newScopes = CollectionUtil.isNotEmpty(list) ? new ArrayList<>(list) : new ArrayList<>();
        this.scopes = newScopes;
        FXUtil.runWait(() -> {
            this.clear();
            this.setItemList(newScopes);
            if (StringUtil.isNotBlank(defaultScope)) {
                this.selectItem(defaultScope);
            }
        });
    }

    /**
     * 清空候选项与文本（对齐原下拉框 clearItems 语义）
     */
    public void clearItems() {
        FXUtil.runWait(() -> {
            this.clear();
            this.clearItemList();
        });
    }

    /**
     * 获取全部候选作用域（未过滤）。
     *
     * @return 候选作用域
     */
    public List<String> getAllScopes() {
        return new ArrayList<>(this.scopes);
    }

    /**
     * 未选中作用域时自动选中首个候选。
     */
    public void selectFirstIfBlank() {
        FXUtil.runWait(() -> {
            if (StringUtil.isBlank(this.getSelectedItem()) && !this.scopes.isEmpty()) {
                this.selectItem(this.scopes.get(0));
            }
        });
    }

    /**
     * 获取适配器
     *
     * @return 适配器
     */
    public ShellDataAdapter getAdapter() {
        return adapter;
    }

    @Override
    public void initNode() {
        this.setTipText(I18nHelper.pleaseSelectDatabase());
        this.setItemList(new ArrayList<>());
        this.skin().setConverter(new SimpleStringConverter<String>() {
            @Override
            public String toString(String o) {
                return o == null ? "" : o;
            }
        });
        super.initNode();
    }
}
