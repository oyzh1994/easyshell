package cn.oyzh.easyshell.store;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.store.jdbc.JdbcStandardStore;
import cn.oyzh.store.jdbc.param.DeleteParam;
import cn.oyzh.store.jdbc.param.QueryParam;
import cn.oyzh.store.jdbc.param.SelectParam;

import java.util.List;

/**
 * shell查询存储
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellQueryStore extends JdbcStandardStore<ShellQuery> {

    /**
     * 当前实例
     */
    public static final ShellQueryStore INSTANCE = new ShellQueryStore();

    /**
     * 根据zk连接id加载列表
     *
     * @param iid zk连接id
     * @return 收藏列表
     */
    public List<ShellQuery> list(String iid) {
        QueryParam param = new QueryParam();
        param.setName("iid");
        param.setData(iid);
        return super.selectList(param);
    }

    /**
     * 根据连接id、数据库名称加载列表
     *
     * @param iid    连接id
     * @param dbName 数据库名称
     * @return 收藏列表
     */
    public List<ShellQuery> list(String iid, String dbName) {
        SelectParam param = new SelectParam();
        param.addQueryParam(QueryParam.of("iid", iid));
        param.addQueryParam(QueryParam.of("dbName", dbName));
        return super.selectList(param);
    }

    /**
     * 根据连接id、数据库名称、模式名称加载列表
     * <p>
     * 模式名称为空时按两级结构处理：数据库名称即模式名称，兼容历史数据；
     * 模式名称非空时按三级结构处理：数据库名称匹配数据库、模式名称匹配模式，
     * 历史数据不做强制迁移。
     *
     * @param iid    连接id
     * @param dbName 数据库名称
     * @param schema 模式名称，为空时按两级结构处理
     * @return 收藏列表
     */
    public List<ShellQuery> list(String iid, String dbName, String schema) {
        SelectParam param = new SelectParam();
        param.addQueryParam(QueryParam.of("iid", iid));
        if (StringUtil.isNotBlank(dbName)) {
            param.addQueryParam(QueryParam.of("dbName", dbName));
        }
        if (StringUtil.isNotBlank(schema)) {
            param.addQueryParam(QueryParam.of("schema", schema));
        }
        return super.selectList(param);
    }

    /**
     * 替换
     *
     * @param model 模型
     * @return 结果
     */
    public boolean replace(ShellQuery model) {
        if (model != null) {
            if (!this.exist(model.getUid())) {
                return this.insert(model);
            }
            return this.update(model);
        }
        return false;
    }

    /**
     * 根据zk连接id删除查询
     *
     * @param iid zk连接id
     * @return 结果
     * @see cn.oyzh.easyshell.domain.ShellConnect
     */
    public boolean deleteByIid(String iid) {
        if (StringUtil.isNotBlank(iid)) {
            DeleteParam param = new DeleteParam();
            param.addQueryParam(QueryParam.of("iid", iid));
            return super.delete(param);
        }
        return false;
    }

    @Override
    protected Class<ShellQuery> modelClass() {
        return ShellQuery.class;
    }
}
