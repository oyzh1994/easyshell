package cn.oyzh.easyshell.mongo.script;

import cn.oyzh.common.json.JSONUtil;
import com.mongodb.MongoNamespace;
import com.mongodb.client.AggregateIterable;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.ReplaceOptions;
import com.mongodb.client.result.DeleteResult;
import com.mongodb.client.result.InsertManyResult;
import com.mongodb.client.result.InsertOneResult;
import com.mongodb.client.result.UpdateResult;
import org.bson.Document;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * MongoScriptCollection 类。
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptCollection {

    private final String dbName;

    private final String collectionName;

    private final MongoCollection<Document> collection;

    /**
     * 构造MongoScriptCollection实例
     *
     * @param collection 参数
     */
    public MongoScriptCollection(MongoCollection<Document> collection) {
        this.dbName = collection.getNamespace().getDatabaseName();
        this.collectionName = collection.getNamespace().getCollectionName();
        this.collection = collection;
    }

    /**
     * 查找
     *
     * @return 处理结果
     */
    public MongoScriptFindCursor find() {
        return this.find(null);
    }

    /**
     * 查找
     *
     * @param doc 参数
     * @return 处理结果
     */
    public MongoScriptFindCursor find(Object doc) {
        Document filter = MongoScriptUtil.toDocumentOrDefault(doc);
        FindIterable<Document> iter = this.collection.find(filter);
        return new MongoScriptFindCursor(this.dbName, this.collectionName, iter);
    }

    /**
     * 插入
     *
     * @param doc 参数
     * @return 处理结果
     */
    public Object insert(Object doc) {
        if (doc instanceof ScriptObjectMirror mirror && mirror.isArray()) {
            return this.insertMany(mirror.values());
        }
        if (doc instanceof Collection<?> c) {
            return this.insertMany(c);
        }
        return this.insertOne(doc);
    }

    /**
     * 插入One
     *
     * @param doc 参数
     * @return 处理结果
     */
    public InsertOneResult insertOne(Object doc) {
        Document document = MongoScriptUtil.toDocument(doc);
        return document != null ? this.collection.insertOne(document) : null;
    }

    /**
     * 插入Many
     *
     * @param doc 参数
     * @return 处理结果
     */
    public InsertManyResult insertMany(Object doc) {
        if (doc instanceof ScriptObjectMirror mirror) {
            return this.insertMany(mirror.values());
        }
        if (doc instanceof Collection<?> collection) {
            List<Document> list = new ArrayList<>();
            for (Object o : collection) {
                Document d = MongoScriptUtil.toDocument(o);
                if (d != null) {
                    list.add(d);
                }
            }
            return this.collection.insertMany(list);
        }
        return null;
    }

    /**
     * 删除
     *
     * @param doc 参数
     * @return 处理结果
     */
    public DeleteResult delete(Object doc) {
        return this.deleteOne(doc);
    }

    /**
     * 删除One
     *
     * @param doc 参数
     * @return 处理结果
     */
    public DeleteResult deleteOne(Object doc) {
        Document filter = MongoScriptUtil.toDocument(doc);
        return filter != null ? this.collection.deleteOne(filter) : null;
    }

    /**
     * 删除Many
     *
     * @return 处理结果
     */
    public DeleteResult deleteMany() {
        return this.deleteMany(null);
    }

    /**
     * 删除Many
     *
     * @param doc 参数
     * @return 处理结果
     */
    public DeleteResult deleteMany(Object doc) {
        Document filter = MongoScriptUtil.toDocumentOrDefault(doc);
        return this.collection.deleteMany(filter);
    }

    /**
     * 更新
     *
     * @param filter 参数
     * @param doc 参数
     * @return 处理结果
     */
    public UpdateResult update(Object filter, Object doc) {
        return this.updateOne(filter, doc);
    }

    /**
     * 更新One
     *
     * @param filter 参数
     * @param doc 参数
     * @return 处理结果
     */
    public UpdateResult updateOne(Object filter, Object doc) {
        Document filterDoc = MongoScriptUtil.toDocument(filter);
        Document updateDoc = MongoScriptUtil.toDocument(doc);
        if (filterDoc != null && updateDoc != null) {
            return this.collection.updateOne(filterDoc, updateDoc);
        }
        return null;
    }

    /**
     * 执行drop处理
     */
    public void drop() {
        this.collection.drop();
    }

    // --- findOne ---

    /**
     * 查找One
     *
     * @return 处理结果
     */
    public Document findOne() {
        return this.collection.find().first();
    }

    /**
     * 查找One
     *
     * @param filter 参数
     * @return 处理结果
     */
    public Document findOne(Object filter) {
        Document f = MongoScriptUtil.toDocument(filter);
        return f != null ? this.collection.find(f).first() : this.collection.find().first();
    }

    // --- findOneAndDelete ---

    /**
     * 查找One删除
     *
     * @param filter 参数
     * @return 处理结果
     */
    public Document findOneAndDelete(Object filter) {
        Document f = MongoScriptUtil.toDocument(filter);
        return f != null ? this.collection.findOneAndDelete(f) : null;
    }

    // --- findOneAndReplace ---

    /**
     * 查找OneReplace
     *
     * @param filter 参数
     * @param replacement 参数
     * @return 处理结果
     */
    public Document findOneAndReplace(Object filter, Object replacement) {
        Document f = MongoScriptUtil.toDocument(filter);
        Document r = MongoScriptUtil.toDocument(replacement);
        if (f != null && r != null) {
            return this.collection.findOneAndReplace(f, r);
        }
        return null;
    }

    // --- findOneAndUpdate ---

    /**
     * 查找One更新
     *
     * @param filter 参数
     * @param update 更新
     * @return 处理结果
     */
    public Document findOneAndUpdate(Object filter, Object update) {
        Document f = MongoScriptUtil.toDocument(filter);
        Document u = MongoScriptUtil.toDocument(update);
        if (f != null && u != null) {
            return this.collection.findOneAndUpdate(f, u);
        }
        return null;
    }

    // --- updateMany ---

    /**
     * 更新Many
     *
     * @param filter 参数
     * @param update 更新
     * @return 处理结果
     */
    public UpdateResult updateMany(Object filter, Object update) {
        Document f = MongoScriptUtil.toDocument(filter);
        Document u = MongoScriptUtil.toDocument(update);
        if (f != null && u != null) {
            return this.collection.updateMany(f, u);
        }
        return null;
    }

    // --- replaceOne ---

    /**
     * 替换One
     *
     * @param filter 参数
     * @param replacement 参数
     * @return 处理结果
     */
    public UpdateResult replaceOne(Object filter, Object replacement) {
        Document f = MongoScriptUtil.toDocument(filter);
        Document r = MongoScriptUtil.toDocument(replacement);
        if (f != null && r != null) {
            return this.collection.replaceOne(f, r);
        }
        return null;
    }

    /**
     * 替换One
     *
     * @param filter 参数
     * @param replacement 参数
     * @param option 选项
     * @return 处理结果
     */
    public UpdateResult replaceOne(Object filter, Object replacement, Object option) {
        Document f = MongoScriptUtil.toDocument(filter);
        Document r = MongoScriptUtil.toDocument(replacement);
        if (f != null && r != null && option instanceof Map<?, ?> o) {
            ReplaceOptions options = JSONUtil.toBean(o, ReplaceOptions.class);
            return this.collection.replaceOne(f, r, options);
        }
        return null;
    }

    // --- countDocuments ---

    /**
     * 统计Documents
     *
     * @return 处理结果
     */
    public long countDocuments() {
        return this.collection.countDocuments();
    }

    /**
     * 统计Documents
     *
     * @param filter 参数
     * @return 处理结果
     */
    public long countDocuments(Object filter) {
        Document f = MongoScriptUtil.toDocument(filter);
        return f != null ? this.collection.countDocuments(f) : this.collection.countDocuments();
    }

    // --- estimatedDocumentCount ---

    /**
     * 获取estimated文档数量
     *
     * @return 处理结果
     */
    public long estimatedDocumentCount() {
        return this.collection.estimatedDocumentCount();
    }

    // --- distinct ---

    /**
     * 获取distinct
     *
     * @param fieldName 字段名称
     * @return 处理结果
     */
    public MongoScriptCursor distinct(String fieldName) {
        return new MongoScriptCursor(this.collection.distinct(fieldName, String.class));
    }

    /**
     * 获取distinct
     *
     * @param fieldName 字段名称
     * @param filter 参数
     * @return 处理结果
     */
    public MongoScriptCursor distinct(String fieldName, Object filter) {
        Document f = MongoScriptUtil.toDocument(filter);
        if (f != null) {
            return new MongoScriptCursor(this.collection.distinct(fieldName, f, String.class));
        }
        return new MongoScriptCursor(this.collection.distinct(fieldName, String.class));
    }

    // --- aggregate ---

    /**
     * 获取aggregate
     *
     * @param pipeline 参数
     * @return 处理结果
     */
    public MongoScriptCursor aggregate(Object pipeline) {
        List<Document> stages = MongoScriptUtil.toDocumentList(pipeline);
        AggregateIterable<Document> iter = this.collection.aggregate(stages);
        iter.allowDiskUse(true);
        return new MongoScriptCursor(iter);
    }

    // --- indexes ---

    /**
     * 创建索引
     *
     * @param keys 参数
     * @return 索引名（DDL 无结果集，此处始终返回 null，避免查询页误弹结果 tab）
     */
    public String createIndex(Object keys) {
        return this.createIndex(keys, null);
    }

    /**
     * 创建索引
     *
     * @param keys 参数
     * @param options 参数
     * @return 结果字符串
     */
    public String createIndex(Object keys, Object options) {
        Document k = MongoScriptUtil.toDocument(keys);
        if (k == null) {
            return null;
        }
        IndexOptions opts = new IndexOptions();
        if (options instanceof Map optMap) {
            if (optMap.containsKey("name")) {
                opts.name(optMap.get("name").toString());
            }
            if (optMap.containsKey("unique")) {
                opts.unique(Boolean.parseBoolean(optMap.get("unique").toString()));
            }
            if (optMap.containsKey("background")) {
                opts.background(Boolean.parseBoolean(optMap.get("background").toString()));
            }
            if (optMap.containsKey("sparse")) {
                opts.sparse(Boolean.parseBoolean(optMap.get("sparse").toString()));
            }
            if (optMap.containsKey("expireAfterSeconds")) {
                opts.expireAfter(Long.parseLong(optMap.get("expireAfterSeconds").toString()), TimeUnit.SECONDS);
            }
        }
        this.collection.createIndex(k, opts);
        // DDL 语句不产生结果集。旧实现直接返回驱动生成的索引名字符串，
        // 会被 ShellMongoClient.parseResult 的兜底分支包装成单行"结果"记录，
        // 导致查询页把 createIndex 误判为查询并弹出结果 tab，故不再回传该字符串。
        return null;
    }

    /**
     * 获取列表Indexes
     *
     * @return 处理结果
     */
    public MongoScriptCursor listIndexes() {
        return new MongoScriptCursor(this.collection.listIndexes());
    }

    /**
     * 执行drop索引处理
     *
     * @param keys 参数
     */
    public void dropIndex(Object keys) {
        Document k = MongoScriptUtil.toDocument(keys);
        if (k != null) {
            this.collection.dropIndex(k);
        }
    }

    /**
     * 执行drop索引By名称处理
     *
     * @param name 名称
     */
    public void dropIndexByName(String name) {
        this.collection.dropIndex(name);
    }

    /**
     * 执行dropIndexes处理
     */
    public void dropIndexes() {
        this.collection.dropIndexes();
    }

    // --- rename ---

    /**
     * 重命名
     *
     * @param newName new名称
     */
    public void rename(String newName) {
        this.collection.renameCollection(new MongoNamespace(this.dbName, newName));
    }
}
