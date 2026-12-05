package cn.oyzh.easyshell.shortcut;

/**
 * Row model used by the shortcut settings table.
 *
 * @author oyzh
 * @since 2026-11-10
 */
public class ShellShortcutKeyEntry {

    private final String actionId;

    private final String key;

    private final String value;

    private final String state;

    private final boolean editable;

    /**
     * 构造ShellShortcutKeyEntry实例
     *
     * @param actionId action标识
     * @param key 键
     * @param value 值
     * @param state 状态
     * @param editable 参数
     */
    public ShellShortcutKeyEntry(String actionId, String key, String value, String state, boolean editable) {
        this.actionId = actionId;
        this.key = key;
        this.value = value;
        this.state = state;
        this.editable = editable;
    }

    /**
     * 获取Action标识
     *
     * @return 获取到的Action标识
     */
    public String getActionId() {
        return this.actionId;
    }

    /**
     * 获取键
     *
     * @return 获取到的键
     */
    public String getKey() {
        return this.key;
    }

    /**
     * 获取值
     *
     * @return 获取到的值
     */
    public String getValue() {
        return this.value;
    }

    /**
     * 获取状态
     *
     * @return 获取到的状态
     */
    public String getState() {
        return this.state;
    }

    /**
     * 判断是否为Editable
     *
     * @return 是否满足条件
     */
    public boolean isEditable() {
        return this.editable;
    }
}
