package cn.oyzh.easyshell.store;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.store.jdbc.JdbcStandardStore;
import cn.oyzh.store.jdbc.param.DeleteParam;
import cn.oyzh.store.jdbc.param.QueryParam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * shell跳板配置存储
 *
 * @author oyzh
 * @since 2025-03-08
 */
public class ShellJumpConfigStore extends JdbcStandardStore<ShellJumpConfig> {

    /**
     * 当前实例
     */
    public static final ShellJumpConfigStore INSTANCE = new ShellJumpConfigStore();

    /**
     * 替换
     *
     * @param models 模型列表
     * @return 结果
     */
    public boolean replace(List<ShellJumpConfig> models) {
        try {
            for (ShellJumpConfig model : models) {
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
    public boolean replace(ShellJumpConfig model) {
        if (super.exist(model.getId())) {
            return super.update(model);
        }
        return this.insert(model);
    }

    @Override
    protected Class<ShellJumpConfig> modelClass() {
        return ShellJumpConfig.class;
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
     * @return ssh跳板配置
     */
    public List<ShellJumpConfig> loadByIid(String iid) {
        if (StringUtil.isEmpty(iid)) {
            return null;
        }
        List<ShellJumpConfig> configs = super.selectList(QueryParam.of("iid", iid));
        // 过滤历史原因造成的无效配置
        List<ShellJumpConfig> results = new ArrayList<>();
        for (ShellJumpConfig config : configs) {
            if (StringUtil.isNotBlank(config.getUser(), config.getHost())) {
                results.add(config);
            }
        }
        // 执行排序
        results.sort(Comparator.comparingInt(ShellJumpConfig::getOrder));
        return results;
    }

    /**
     * 按shell连接id分组加载全部配置
     *
     * @return 配置映射
     */
    public Map<String, List<ShellJumpConfig>> loadGroupByIid() {
        List<ShellJumpConfig> configs = super.selectList();
        Map<String, List<ShellJumpConfig>> results = new HashMap<>();
        for (ShellJumpConfig config : configs) {
            // 过滤历史原因造成的无效配置
            if (StringUtil.isNotBlank(config.getUser(), config.getHost())) {
                results.computeIfAbsent(config.getIid(), key -> new ArrayList<>()).add(config);
            }
        }
        // 执行排序
        for (List<ShellJumpConfig> list : results.values()) {
            list.sort(Comparator.comparingInt(ShellJumpConfig::getOrder));
        }
        return results;
    }
}
