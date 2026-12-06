package cn.oyzh.easyshell.query;

import cn.oyzh.fx.db.query.DBQueryPromptItem;
import cn.oyzh.fx.db.query.DBSqlQueryToken;
import cn.oyzh.fx.db.query.DBSqlQueryTokenAnalyzer;

/**
 * 带连接上下文的SQL补全解析器
 * <p>
 * 补全对象来自具体连接（连接对象id）与具体作用域（库/模式），
 * 解析器自身不持有客户端或连接对象，只保存连接标识与作用域名称，
 * 避免不同连接之间互相混用补全索引。
 *
 * @param <E> 提示项类型
 * @param <T> 词元类型
 * @author oyzh
 * @since 2026-12-06
 */
public abstract class ShellDBSqlQueryTokenAnalyzer<E extends DBQueryPromptItem, T extends DBSqlQueryToken>
        extends DBSqlQueryTokenAnalyzer<E, T> {

    /**
     * 连接标识（连接对象id）
     */
    private volatile String connectId;

    /**
     * 作用域（库名称或模式名称）
     */
    private volatile String scope;

    /**
     * 绑定补全上下文
     *
     * @param connectId 连接标识
     * @param scope     作用域
     */
    public void context(String connectId, String scope) {
        this.connectId = connectId;
        this.scope = scope;
    }

    /**
     * 获取连接标识
     *
     * @return 连接标识
     */
    public String connectId() {
        return this.connectId;
    }

    /**
     * 获取作用域
     *
     * @return 作用域
     */
    public String scope() {
        return this.scope;
    }
}
