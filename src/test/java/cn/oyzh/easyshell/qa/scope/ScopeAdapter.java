package cn.oyzh.easyshell.qa.scope;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBSchema;

import java.util.List;

/**
 * 数据库/模式生命周期测试的方言适配器。
 *
 * <p>把「如何构造库/模式对象」「如何回读名称」这两个方言相关的点收敛到这里，
 * 让 {@link ScopeLifecycleRunner} 的场景可以用与方言无关的方式狠测真实 {@link DBClient} API。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public interface ScopeAdapter {

    /** 能力模型。 */
    ScopeCapability capability();

    /** 底层客户端（真实库层入口）。 */
    DBClient client();

    /** 当前作用域库名（模式回读时用，可为 null）。 */
    String dbName();

    /**
     * 构造一个库对象用于创建。
     *
     * @param name 库名
     * @return 库对象
     */
    DBDatabase newDatabase(String name);

    /**
     * 构造一个「已存在」的库对象用于改名（需设置 originalName 为原名）。
     *
     * @param originalName 原名
     * @param newName      新名
     * @return 库对象
     */
    DBDatabase renameDatabase(String originalName, String newName);

    /**
     * 构造一个模式对象用于创建。
     *
     * @param name 模式名
     * @return 模式对象
     */
    DBSchema newSchema(String name);

    /**
     * 构造一个「已存在」的模式对象用于改名（需设置 originalName 为原名）。
     * Oracle 还需设置新口令。
     *
     * @param originalName 原名
     * @param newName      新名
     * @return 模式对象
     */
    DBSchema renameSchema(String originalName, String newName);

    /** 回读所有库名。 */
    List<String> databaseNames();

    /** 回读当前作用域所有模式名。 */
    List<String> schemaNames();

    /**
     * 该方言是否支持在模式内创建测试对象（纯能力探测，无副作用）。
     */
    default boolean supportsSchemaObjects() {
        return false;
    }

    /**
     * 在指定模式内创建一个测试表（用于「删含对象的模式」场景）。
     * 不支持的模式返回 false。
     */
    default boolean createTableInSchema(String schema) {
        return false;
    }

    /** 删除指定模式内的测试表。 */
    default void dropTableInSchema(String schema) {
    }

    /** 测试表在指定模式内是否存在。 */
    default boolean tableExistsInSchema(String schema) {
        return false;
    }
}
