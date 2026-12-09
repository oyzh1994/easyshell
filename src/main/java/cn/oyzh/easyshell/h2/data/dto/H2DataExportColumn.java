package cn.oyzh.easyshell.h2.data.dto;

import cn.oyzh.easyshell.h2.object.H2Column;

/**
 * H2 数据导出字段。
 *
 * @since 2026-11-03
 */
public class H2DataExportColumn extends H2Column {

    private boolean selected = true;

    /**
     * 判断是否为Selected
     *
     * @return 是否满足条件
     */
    public boolean isSelected() {
        return this.selected;
    }

    /**
     * 设置Selected
     *
     * @param selected 参数
     */
    public void setSelected(boolean selected) {
        this.selected = selected;
    }
}
