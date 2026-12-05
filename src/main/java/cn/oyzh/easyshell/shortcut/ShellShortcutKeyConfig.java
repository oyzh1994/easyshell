package cn.oyzh.easyshell.shortcut;

import java.util.ArrayList;
import java.util.List;

/**
 * Persisted shortcut configuration. Built-in maps are recreated at runtime and
 * intentionally are not serialized, so application upgrades can always provide
 * new defaults without overwriting a user copy.
 *
 * @author oyzh
 * @since 2026-11-10
 */
public class ShellShortcutKeyConfig {

    private String selectedKeyMapId;

    private List<ShellShortcutKeyMap> keyMaps = new ArrayList<>();

    /**
     * 获取Selected键映射标识
     *
     * @return 获取到的Selected键映射标识
     */
    public String getSelectedKeyMapId() {
        return this.selectedKeyMapId;
    }

    /**
     * 设置Selected键映射标识
     *
     * @param selectedKeyMapId selected键映射标识
     */
    public void setSelectedKeyMapId(String selectedKeyMapId) {
        this.selectedKeyMapId = selectedKeyMapId;
    }

    /**
     * 获取键Maps
     *
     * @return 获取到的键Maps
     */
    public List<ShellShortcutKeyMap> getKeyMaps() {
        return this.keyMaps;
    }

    /**
     * 设置键Maps
     *
     * @param keyMaps 键Maps
     */
    public void setKeyMaps(List<ShellShortcutKeyMap> keyMaps) {
        this.keyMaps = keyMaps == null ? new ArrayList<>() : keyMaps;
    }
}
