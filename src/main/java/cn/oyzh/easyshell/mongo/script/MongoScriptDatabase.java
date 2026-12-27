package cn.oyzh.easyshell.mongo.script;

import cn.oyzh.easyshell.mongo.ShellMongoUserUtil;
import com.mongodb.client.AggregateIterable;
import com.mongodb.client.ChangeStreamIterable;
import com.mongodb.client.ListCollectionsIterable;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoIterable;
import com.mongodb.client.model.CreateCollectionOptions;
import com.mongodb.client.model.CreateViewOptions;
import com.mongodb.client.model.ValidationAction;
import com.mongodb.client.model.ValidationLevel;
import com.mongodb.client.model.ValidationOptions;
import org.bson.Document;

import java.util.List;
import java.util.Map;

/**
 * MongoScriptDatabase 类。
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptDatabase {

    private final MongoDatabase database;

    private final MongoClient mongoClient;

    /**
     * 构造MongoScriptDatabase实例
     *
     * @param database 数据库
     */
    public MongoScriptDatabase(MongoDatabase database) {
        this(database, null);
    }

    /**
     * 构造MongoScriptDatabase实例
     *
     * @param database    数据库
     * @param mongoClient 客户端，用于支持 getSiblingDB
     */
    public MongoScriptDatabase(MongoDatabase database, MongoClient mongoClient) {
        this.database = database;
        this.mongoClient = mongoClient;
    }

    /**
     * mongosh 的 db.getSiblingDB(name)：切换到同一客户端下的另一个库
     *
     * @param name 数据库名
     * @return 目标库包装
     */
    public MongoScriptDatabase getSiblingDB(String name) {
        if (this.mongoClient == null) {
            throw new IllegalStateException("getSiblingDB requires a MongoClient binding");
        }
        return new MongoScriptDatabase(this.mongoClient.getDatabase(name), this.mongoClient);
    }

    /**
     * mongosh 的 db.dropDatabase()：删除当前数据库
     */
    public void dropDatabase() {
        this.database.drop();
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return this.database.getName();
    }

    /**
     * 获取Collection
     *
     * @param name 名称
     * @return 获取到的Collection
     */
    public MongoScriptCollection getCollection(String name) {
        MongoCollection<Document> collection = this.database.getCollection(name);
        return new MongoScriptCollection(collection);
    }

    /**
     * 创建Collection
     *
     * @param name 名称
     * @return 处理结果
     */
    public MongoScriptDatabase createCollection(String name) {
        this.database.createCollection(name);
        return this;
    }

    /**
     * 创建Collection
     *
     * @param name 名称
     * @param options 参数
     * @return 处理结果
     */
    public MongoScriptDatabase createCollection(String name, Object options) {
        CreateCollectionOptions opts = new CreateCollectionOptions();
        if (options instanceof Map optMap) {
            if (optMap.containsKey("capped")) {
                opts.capped(Boolean.parseBoolean(optMap.get("capped").toString()));
            }
            if (optMap.containsKey("sizeInBytes")) {
                opts.sizeInBytes(Long.parseLong(optMap.get("sizeInBytes").toString()));
            } else if (optMap.containsKey("size")) {
                // mongosh  capped 集合用 size 指定字节数
                opts.sizeInBytes(Long.parseLong(optMap.get("size").toString()));
            }
            if (optMap.containsKey("maxDocuments")) {
                opts.maxDocuments(Long.parseLong(optMap.get("maxDocuments").toString()));
            } else if (optMap.containsKey("max")) {
                opts.maxDocuments(Long.parseLong(optMap.get("max").toString()));
            }
            // mongosh 的 validator / validationLevel / validationAction
            if (optMap.containsKey("validator")
                    || optMap.containsKey("validationLevel")
                    || optMap.containsKey("validationAction")) {
                ValidationOptions validation = new ValidationOptions();
                if (optMap.get("validator") != null) {
                    validation.validator(MongoScriptUtil.toDocumentOrDefault(optMap.get("validator")));
                }
                if (optMap.get("validationLevel") != null) {
                    validation.validationLevel(ValidationLevel.valueOf(
                            optMap.get("validationLevel").toString().toUpperCase()));
                }
                if (optMap.get("validationAction") != null) {
                    validation.validationAction(ValidationAction.valueOf(
                            optMap.get("validationAction").toString().toUpperCase()));
                }
                opts.validationOptions(validation);
            }
        }
        this.database.createCollection(name, opts);
        return this;
    }

    /**
     * 执行drop处理
     */
    public void drop() {
        this.database.drop();
    }

    /**
     * 运行命令
     *
     * @param command 命令
     * @return 处理结果
     */
    public Document runCommand(Object command) {
        if (command instanceof Map map) {
            return this.database.runCommand(new Document(map));
        }
        return null;
    }

    /**
     * 创建视图
     *
     * @param name 名称
     * @param viewOn 视图On
     * @param pipeline 参数
     */
    public void createView(String name, String viewOn, Object pipeline) {
        List<Document> stages = MongoScriptUtil.toDocumentList(pipeline);
        this.database.createView(name, viewOn, stages);
    }

    /**
     * 创建视图
     *
     * @param name 名称
     * @param viewOn 视图On
     * @param pipeline 参数
     * @param options 参数
     */
    public void createView(String name, String viewOn, Object pipeline, Object options) {
        List<Document> stages = MongoScriptUtil.toDocumentList(pipeline);
        CreateViewOptions opts = new CreateViewOptions();
        this.database.createView(name, viewOn, stages, opts);
    }

    /**
     * 获取aggregate
     *
     * @param pipeline 参数
     * @return 处理结果
     */
    public MongoScriptCursor aggregate(Object pipeline) {
        List<Document> stages = MongoScriptUtil.toDocumentList(pipeline);
        AggregateIterable<Document> iter = this.database.aggregate(stages);
        iter.allowDiskUse(true);
        return new MongoScriptCursor(iter);
    }

    /**
     * 获取watch
     *
     * @return 处理结果
     */
    public MongoScriptCursor watch() {
        ChangeStreamIterable<Document> iter = this.database.watch();
        return new MongoScriptCursor(iter);
    }

    /**
     * 获取watch
     *
     * @param pipeline 参数
     * @return 处理结果
     */
    public MongoScriptCursor watch(Object pipeline) {
        List<Document> stages = MongoScriptUtil.toDocumentList(pipeline);
        ChangeStreamIterable<Document> iter = this.database.watch(stages);
        return new MongoScriptCursor(iter);
    }

    /**
     * 获取列表CollectionNames
     *
     * @return 处理结果
     */
    public MongoScriptCursor listCollectionNames() {
        MongoIterable<String> iter = this.database.listCollectionNames();
        return new MongoScriptCursor(iter);
    }

    /**
     * 获取列表Collections
     *
     * @return 处理结果
     */
    public MongoScriptCursor listCollections() {
        ListCollectionsIterable<Document> iter = this.database.listCollections();
        return new MongoScriptCursor(iter);
    }

    /**
     * 获取Users
     *
     * @return 获取到的Users
     */
    public Document getUsers() {
        return ShellMongoUserUtil.getUsers(this.database);
    }

    /**
     * 获取用户
     *
     * @param userName 用户名称
     * @return 获取到的用户
     */
    public Document getUser(String userName) {
        return ShellMongoUserUtil.getUser(this.database, userName);
    }

    /**
     * 获取drop用户
     *
     * @param userName 用户名称
     * @return 处理结果
     */
    public Document dropUser(String userName) {
        return ShellMongoUserUtil.dropUser(this.database, userName);
    }

    /**
     * 创建用户
     *
     * @param userName 用户名称
     * @param password 密码
     * @param roles 参数
     * @return 处理结果
     */
    public Document createUser(String userName, String password, List<Document> roles) {
        return ShellMongoUserUtil.createUser(this.database, userName, password, roles);
    }
}
