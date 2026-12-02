package cn.oyzh.easyshell.db.info;

/**
 * 数据库对象信息数据提供者
 * <p>
 * 由树节点查询当前对象并生成对应类型的信息数据，
 * 信息页控制器只依赖本接口，不感知具体数据库对象类型。
 *
 * @param <T> 信息数据类型
 * @author oyzh
 * @since 2026-12-02
 */
@FunctionalInterface
public interface ShellDBInfoProvider<T> {

    /**
     * 加载信息数据
     *
     * @return 信息数据，对象不存在时返回 null
     */
    T loadInfoData();
}
