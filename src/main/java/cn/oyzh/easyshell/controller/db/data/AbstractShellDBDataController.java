package cn.oyzh.easyshell.controller.db.data;

import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.fx.plus.controller.StageController;

/**
 * 数据工作流公共控制器基类
 * <p>
 * 统一入口为 {@link ShellDataViewFactory}，
 * 数据库差异由 {@link ShellDataAdapter} 承载。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public abstract class AbstractShellDBDataController extends StageController {

    /**
     * 解析适配器
     *
     * @param client 客户端
     * @return 适配器
     */
    protected ShellDataAdapter adapterOf(Object client) {
        ShellDataAdapter adapter = ShellDataAdapters.of(client);
        if (adapter == null) {
            throw new IllegalStateException("unsupported data provider: " + (client == null ? "null" : client.getClass().getName()));
        }
        return adapter;
    }
}
