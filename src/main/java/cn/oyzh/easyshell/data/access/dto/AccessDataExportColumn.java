package cn.oyzh.easyshell.data.access.dto;

import cn.oyzh.easyshell.access.object.AccessColumn;

/**
 * Access 数据导出字段。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessDataExportColumn extends AccessColumn {

    private boolean selected = true;

    /**
     * 判断是否为选中状态
     *
     * @return 是否选中
     */
    public boolean isSelected() {
        return this.selected;
    }

    /**
     * 设置选中状态
     *
     * @param selected 是否选中
     */
    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
