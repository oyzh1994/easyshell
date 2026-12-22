package cn.oyzh.easyshell.store;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellSSLConfig;
import cn.oyzh.store.jdbc.JdbcStandardStore;
import cn.oyzh.store.jdbc.param.DeleteParam;
import cn.oyzh.store.jdbc.param.QueryParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ssl配置存储
 *
 * @author oyzh
 * @since 2025-03-08
 */
public class ShellSSLConfigStore extends JdbcStandardStore<ShellSSLConfig> {

    /**
     * 当前实例
     */
    public static final ShellSSLConfigStore INSTANCE = new ShellSSLConfigStore();

    /**
     * 替换
     *
     * @param model 模型
     * @return 结果
     */
    public boolean replace(ShellSSLConfig model) {
        // 根据id判断
        String id = model.getId();
        if (StringUtil.isNotBlank(id) || super.exist(id)) {
            return super.update(model);
        }
        // 根据iid判断
        String iid = model.getIid();
        if (StringUtil.isNotBlank(iid)) {
            Map<String, Object> params = new HashMap<>();
            params.put("iid", iid);
            if (super.exist(params)) {
                return super.update(model);
            }
        }
        return this.insert(model);
    }

    /**
     * 根据shell连接id获取配置
     *
     * @param iid shell连接id
     * @return sasl配置
     */
    public ShellSSLConfig getByIid(String iid) {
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
    public Map<String, ShellSSLConfig> loadGroupByIid() {
        List<ShellSSLConfig> configs = super.selectList();
        Map<String, ShellSSLConfig> results = new HashMap<>();
        for (ShellSSLConfig config : configs) {
            results.putIfAbsent(config.getIid(), config);
        }
        return results;
    }

    @Override
    protected Class<ShellSSLConfig> modelClass() {
        return ShellSSLConfig.class;
    }
}
