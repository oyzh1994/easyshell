package cn.oyzh.easyshell.store;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellTunnelingConfig;
import cn.oyzh.store.jdbc.JdbcStandardStore;
import cn.oyzh.store.jdbc.param.DeleteParam;
import cn.oyzh.store.jdbc.param.QueryParam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * shell隧道配置存储
 *
 * @author oyzh
 * @since 2025-03-08
 */
public class ShellTunnelingConfigStore extends JdbcStandardStore<ShellTunnelingConfig> {

    /**
     * 当前实例
     */
    public static final ShellTunnelingConfigStore INSTANCE = new ShellTunnelingConfigStore();

    /**
     * 替换
     *
     * @param models 模型列表
     * @return 结果
     */
    public boolean replace(List<ShellTunnelingConfig> models) {
        try {
            for (ShellTunnelingConfig model : models) {
                this.replace(model);
            }
            return true;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return false;
    }

    /**
     * 替换
     *
     * @param model 模型
     * @return 结果
     */
    public boolean replace(ShellTunnelingConfig model) {
        if (super.exist(model.getId())) {
            return super.update(model);
        }
        return this.insert(model);
    }

    @Override
    protected Class<ShellTunnelingConfig> modelClass() {
        return ShellTunnelingConfig.class;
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
     * 根据shell连接id获取配置
     *
     * @param iid shell连接id
     * @return ssh配置
     */
    public List<ShellTunnelingConfig> loadByIid(String iid) {
        if (StringUtil.isEmpty(iid)) {
            return null;
        }
        return super.selectList(QueryParam.of("iid", iid));
    }

    /**
     * 按shell连接id分组加载全部配置
     *
     * @return 配置映射
     */
    public Map<String, List<ShellTunnelingConfig>> loadGroupByIid() {
        List<ShellTunnelingConfig> configs = super.selectList();
        Map<String, List<ShellTunnelingConfig>> results = new HashMap<>();
        for (ShellTunnelingConfig config : configs) {
            results.computeIfAbsent(config.getIid(), key -> new ArrayList<>()).add(config);
        }
        return results;
    }
}
