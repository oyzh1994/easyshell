package cn.oyzh.easyshell.db.data;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.data.dto.DBDataTransportObject;

import java.util.List;

/**
 * 数据传输对象选择规则。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellDataTransportSelection {

    /**
     * 判断指定对象是否属于待传输范围。
     * <p>
     * {@code null} 表示旧入口未指定选择，由 Handler 自动补齐依赖对象；
     * 空列表表示新页面已明确取消全部选择，不应回退为全部传输。
     *
     * @param selection 已选择对象
     * @param name      对象名称
     * @return 是否传输
     */
    public static boolean contains(List<DBDataTransportObject> selection, String name) {
        return selection == null
                || selection.stream().anyMatch(object -> StringUtil.equals(object.getName(), name));
    }

    /**
     * 构造ShellDataTransportSelection实例
     */
    private ShellDataTransportSelection() {
    }
}
