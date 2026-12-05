package cn.oyzh.easyshell.mongo.script;

import com.mongodb.client.FindIterable;
import org.bson.Document;

/**
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptFindCursor extends MongoScriptCursor {

    private final String dbName;

    private final String collectionName;

    private final FindIterable<Document> cursor;

    /**
     * 构造MongoScriptFindCursor实例
     *
     * @param dbName 数据库名称
     * @param collectionName collection名称
     * @param cursor 参数
     */
    public MongoScriptFindCursor(String dbName, String collectionName, FindIterable<Document> cursor) {
        super(cursor);
        this.dbName = dbName;
        this.collectionName = collectionName;
        this.cursor = cursor;
    }

    /**
     * 获取数据库名称
     *
     * @return 获取到的数据库名称
     */
    public String getDbName() {
        return dbName;
    }

    /**
     * 获取Collection名称
     *
     * @return 获取到的Collection名称
     */
    public String getCollectionName() {
        return collectionName;
    }

    /**
     * 获取限制
     *
     * @param n 参数
     * @return 处理结果
     */
    public MongoScriptFindCursor limit(int n) {
        return new MongoScriptFindCursor(this.dbName, this.collectionName, this.cursor.limit(n));
    }

    /**
     * 获取skip
     *
     * @param n 参数
     * @return 处理结果
     */
    public MongoScriptFindCursor skip(int n) {
        return new MongoScriptFindCursor(this.dbName, this.collectionName, this.cursor.skip(n));
    }

    /**
     * 获取explain
     *
     * @return 处理结果
     */
    public Document explain() {
       return this.cursor.explain();
    }
}