package cn.oyzh.easyshell.domain;

import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;

/**
 * Shell shortcut configuration.
 *
 * @author oyzh
 * @since 2026-11-10
 */
@Table("t_shortcut")
public class ShellShortcut implements Serializable {

    /**
     * The single shortcut configuration row.
     */
    public static final String DEFAULT_ID = "default";

    @Column
    @PrimaryKey
    private String id = DEFAULT_ID;

    /**
     * Whether shortcut handling is enabled.
     */
    @Column
    private Boolean enabled;

    /**
     * Serialized user key maps and selected key map id.
     */
    @Column
    private String keyMapsJson;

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
     * 判断是否为Enabled
     *
     * @return 是否满足条件
     */
    public boolean isEnabled() {
        return this.enabled == null || this.enabled;
    }

    /**
     * 设置Enabled
     *
     * @param enabled 参数
     */
    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 获取键MapsJSON
     *
     * @return 获取到的键MapsJSON
     */
    public String getKeyMapsJson() {
        return this.keyMapsJson;
    }

    /**
     * 设置键MapsJSON
     *
     * @param keyMapsJson 键MapsJSON
     */
    public void setKeyMapsJson(String keyMapsJson) {
        this.keyMapsJson = keyMapsJson;
    }

    /**
     * Replaces this object's persisted fields with a synchronized copy.
     *
     * @param shortcut 参数
     */
    public void copy(ShellShortcut shortcut) {
        if (shortcut != null) {
            this.id = DEFAULT_ID;
            this.enabled = shortcut.enabled;
            this.keyMapsJson = shortcut.keyMapsJson;
        }
    }

    /**
     * Creates an independent copy for export and synchronization.
     */
    public ShellShortcut copy() {
        ShellShortcut copy = new ShellShortcut();
        copy.copy(this);
        return copy;
    }
}
