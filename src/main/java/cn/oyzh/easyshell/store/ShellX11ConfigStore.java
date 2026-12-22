package cn.oyzh.easyshell.store;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellX11Config;
import cn.oyzh.store.jdbc.JdbcStandardStore;
import cn.oyzh.store.jdbc.param.DeleteParam;
import cn.oyzh.store.jdbc.param.QueryParam;
import cn.oyzh.store.jdbc.param.SelectParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * x11配置存储
 *
 * @author oyzh
 * @since 2025-03-08
 */
public class ShellX11ConfigStore extends JdbcStandardStore<ShellX11Config> {

    /**
     * 当前实例
     */
    public static final ShellX11ConfigStore INSTANCE = new ShellX11ConfigStore();

    /**
     * 替换
     *
     * @param model 模型
     * @return 结果
     */
    public boolean replace(ShellX11Config model) {
        String iid = model.getIid();
        SelectParam param = new SelectParam();
        param.addQueryParam(QueryParam.of("iid", iid));
        if (super.selectOne(param) != null) {
            return super.update(model);
        }
        return this.insert(model);
    }

    /**
     * 根据shell连接id获取配置
     *
     * @param iid shell连接id
     * @return sasl配置
     */
    public ShellX11Config getByIid(String iid) {
        if (StringUtil.isEmpty(iid)) {
            return null;
        }
        return super.selectOne(QueryParam.of("iid", iid));
    }

    /**
     * 根据iid删除
     *
     * @param iid shell连接id
     * @return 结果
     */
    public boolean deleteByIid(String iid) {
        if (StringUtil.isNotBlank(iid)) {
            DeleteParam param = new DeleteParam();
            param.addQueryParam(new QueryParam("iid", iid));
            return super.delete(param);
        }
        return false;
    }

    /**
     * 按shell连接id分组加载全部配置
     *
     * @return 配置映射
     */
    public Map<String, ShellX11Config> loadGroupByIid() {
        List<ShellX11Config> configs = super.selectList();
        Map<String, ShellX11Config> results = new HashMap<>();
        for (ShellX11Config config : configs) {
            results.putIfAbsent(config.getIid(), config);
        }
        return results;
    }

    @Override
    protected Class<ShellX11Config> modelClass() {
        return ShellX11Config.class;
    }
}
