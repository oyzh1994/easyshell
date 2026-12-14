package cn.oyzh.easyshell.tabs.db.table;

import cn.oyzh.easyshell.tabs.db.ShellDBTabIdentity;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import javafx.scene.control.Tab;

import java.util.Collection;

/**
 * 统一表设计页的标签页查找工具。
 * <p>
 * 九类 TabPane 收到表设计事件后，只负责按「来源作用域 + 表名」查找已有页面，
 * 其余加载、保存、预览逻辑都在统一页内。作用域按连接、库、模式组成业务身份比较，
 * 刷新重建节点后仍能定位到原页面，同时避免不同连接下同名库/模式共用设计页。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public final class ShellDBTableDesignTabUtil {

    /**
     * 私有构造，禁止实例化
     */
    private ShellDBTableDesignTabUtil() {
    }

    /**
     * 查找指定作用域节点上已打开的表设计页。
     *
     * @param tabs      当前标签页集合
     * @param target    表设计目标
     * @param tableName 表名称
     * @return 已打开的页，未打开返回 {@code null}
     */
    public static ShellDBTableDesignTab find(Collection<Tab> tabs, ShellTableTarget<?> target, String tableName) {
        if (tabs == null || target == null) {
            return null;
        }
        for (Tab tab : tabs) {
            if (tab instanceof ShellDBTableDesignTab designTab
                    && ShellDBTabIdentity.sameScope(designTab.target(), target)
                    && StringUtil.equalsIgnoreCase(tableName, designTab.tableName())) {
                return designTab;
            }
        }
        return null;
    }
}
