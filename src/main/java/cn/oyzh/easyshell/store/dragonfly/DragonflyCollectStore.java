package cn.oyzh.easyshell.store.dragonfly;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.dragonfly.ShellDragonflyCollect;
import cn.oyzh.store.jdbc.JdbcStandardStore;
import cn.oyzh.store.jdbc.param.DeleteParam;
import cn.oyzh.store.jdbc.param.QueryParam;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * dragonfly收藏存储
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class DragonflyCollectStore extends JdbcStandardStore<ShellDragonflyCollect> {

    /**
     * 当前实例
     */
    public static final DragonflyCollectStore INSTANCE = new DragonflyCollectStore();

    /**
     * 根据连接id加载收藏列表
     *
     * @param iid 连接id
     * @return 收藏列表
     */
    public List<ShellDragonflyCollect> loadByIid(String iid) {
        QueryParam param = new QueryParam();
        param.setName("iid");
        param.setData(iid);
        return super.selectList(param);
        //        List<ShellDragonflyCollect> collects = super.selectList(param);
        //        if (CollectionUtil.isNotEmpty(collects)) {
        //            return collects.parallelStream().map(ShellDragonflyCollect::getKey).collect(Collectors.toList());
        //        }
        //        return Collections.emptyList();
    }

    /**
     * 替换
     *
     * @param iid     连接id
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public boolean replace(String iid, int dbIndex, String key) {
        return this.replace(new ShellDragonflyCollect(iid, dbIndex, key));
    }

    /**
     * 替换
     *
     * @param model 模型
     * @return 结果
     */
    public boolean replace(ShellDragonflyCollect model) {
        if (model != null && !this.exist(model.getIid(), model.getDbIndex(), model.getKey())) {
            return this.insert(model);
        }
        return false;
    }

    // /**
    //  * 删除
    //  *
    //  * @param iid 连接id
    //  * @return 结果
    //  */
    // public boolean delete(String iid) {
    //     if (StringUtil.isNotBlank(iid)) {
    //         DeleteParam param = new DeleteParam();
    //         param.addQueryParam(QueryParam.of("iid", iid));
    //         return this.delete(param);
    //     }
    //     return false;
    // }

    /**
     * 删除
     *
     * @param iid     连接id
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public boolean delete(String iid, Integer dbIndex, String key) {
        if (StringUtil.isNotBlank(iid) && StringUtil.isNotBlank(key)) {
            DeleteParam param = new DeleteParam();
            param.addQueryParam(QueryParam.of("key", key));
            param.addQueryParam(QueryParam.of("iid", iid));
            param.addQueryParam(QueryParam.of("dbIndex", dbIndex));
            return this.delete(param);
        }
        return false;
    }

    /**
     * 是否存在
     *
     * @param iid     数据id
     * @param dbIndex db索引
     * @param key     键
     * @return 结果
     */
    public boolean exist(String iid, int dbIndex, String key) {
        if (StringUtil.isNotBlank(iid) && StringUtil.isNotBlank(key)) {
            Map<String, Object> params = new HashMap<>();
            params.put("iid", iid);
            params.put("key", key);
            params.put("dbIndex", dbIndex);
            return super.exist(params);
        }
        return false;
    }

    @Override
    protected Class<ShellDragonflyCollect> modelClass() {
        return ShellDragonflyCollect.class;
    }

    /**
     * 根据iid删除
     *
     * @param iid 连接id
     * @return 结果
     */
    public boolean deleteByIid(String iid) {
        if (StringUtil.isNotBlank(iid)) {
            DeleteParam param = new DeleteParam();
            param.addQueryParam(QueryParam.of("iid", iid));
            return super.delete(param);
        }
        return false;
    }
}
