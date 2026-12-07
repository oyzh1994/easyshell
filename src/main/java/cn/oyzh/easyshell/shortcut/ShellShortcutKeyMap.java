package cn.oyzh.easyshell.shortcut;

import cn.oyzh.common.util.CollectionUtil;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A named shortcut key map.
 *
 * @author oyzh
 * @since 2026-11-10
 */
public class ShellShortcutKeyMap {

    private String id;

    private String name;

    private String platform;

    private boolean builtIn;

    private Map<String, List<String>> bindings = new LinkedHashMap<>();

    /**
     * 获取标识
     *
     * @return 获取到的标识
     */
    public String getId() {
        return this.id;
    }

    /**
     * 设置标识
     *
     * @param id 标识
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取Platform
     *
     * @return 获取到的Platform
     */
    public String getPlatform() {
        return this.platform;
    }

    /**
     * 设置Platform
     *
     * @param platform 参数
     */
    public void setPlatform(String platform) {
        this.platform = platform;
    }

    /**
     * 判断是否为BuiltIn
     *
     * @return 是否满足条件
     */
    public boolean isBuiltIn() {
        return this.builtIn;
    }

    /**
     * 设置BuiltIn
     *
     * @param builtIn builtIn
     */
    public void setBuiltIn(boolean builtIn) {
        this.builtIn = builtIn;
    }

    /**
     * 获取Bindings
     *
     * @return 获取到的Bindings
     */
    public Map<String, List<String>> getBindings() {
        return this.bindings;
    }

    /**
     * 设置Bindings
     *
     * @param bindings 参数
     */
    public void setBindings(Map<String, List<String>> bindings) {
        this.bindings = bindings == null ? new LinkedHashMap<>() : new LinkedHashMap<>(bindings);
    }

    /**
     * 获取bindings
     *
     * @param actionId action标识
     * @return 结果字符串
     */
    public List<String> bindings(String actionId) {
        List<String> values = this.bindings.get(actionId);
        return values == null ? List.of() : List.copyOf(values);
    }

    /**
     * 执行bindings处理
     *
     * @param actionId action标识
     * @param values 值列表
     */
    public void bindings(String actionId, List<String> values) {
        if (CollectionUtil.isEmpty(values)) {
            this.bindings.remove(actionId);
        } else {
            this.bindings.put(actionId, new ArrayList<>(values));
        }
    }

    /**
     * 获取platform类型
     *
     * @return 处理结果
     */
    public ShellShortcutPlatform platformType() {
        return ShellShortcutPlatform.fromId(this.platform);
    }

    /**
     * Creates a deep copy. Copies are always editable.
     */
    public ShellShortcutKeyMap copy() {
        ShellShortcutKeyMap copy = new ShellShortcutKeyMap();
        copy.id = this.id;
        copy.name = this.name;
        copy.platform = this.platform;
        copy.builtIn = false;
        this.bindings.forEach((key, value) -> copy.bindings.put(key, new ArrayList<>(value)));
        return copy;
    }

    @Override
    public String toString() {
        return this.name;
    }
}
