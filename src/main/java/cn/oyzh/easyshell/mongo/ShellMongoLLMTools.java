package cn.oyzh.easyshell.mongo;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.LLMDBToolsUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.mongo.bucket.MongoBucket;
import cn.oyzh.easyshell.mongo.collection.MongoCollection;
import cn.oyzh.easyshell.mongo.function.MongoFunction;
import cn.oyzh.easyshell.mongo.user.MongoUser;
import cn.oyzh.easyshell.mongo.user.MongoUserRole;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import org.bson.Document;
import org.bson.json.JsonWriterSettings;

import java.util.ArrayList;
import java.util.List;

/**
 * LLM tools bound to a MongoDB connection.
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class ShellMongoLLMTools implements LLMTools {

    private static final JsonWriterSettings JSON_SETTINGS = JsonWriterSettings.builder()
            .indent(true)
            .build();

    private ShellMongoClient client;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellMongoClient client) {
        this.client = client;
    }

    /**
     * 运行命令
     *
     * @param database 数据库
     * @param command 命令
     * @return 结果字符串
     */
    @Tool(name = "run_command", value = "Run a standard MongoDB database command encoded as a strict JSON object")
    public String runCommand(
            @P(name = "database", value = "MongoDB database name") String database,
            @P(name = "command", value = "MongoDB command as a strict JSON object") String command) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (StringUtil.isBlank(database)) {
            return "Database is required.";
        }
        if (StringUtil.isBlank(command)) {
            return "Command is required.";
        }
        try {
            Document result = this.client.runCommand(database, Document.parse(command.strip()));
            if (result == null) {
                return "OK";
            }
            Object ok = result.get("ok");
            String json = result.toJson(JSON_SETTINGS);
            if (ok instanceof Number number && number.doubleValue() != 1.0) {
                return "Execution failed: " + json;
            }
            return json;
        } catch (Exception ex) {
            String message = ex.getMessage();
            return "Execution failed: " + (StringUtil.isBlank(message)
                    ? ex.getClass().getSimpleName() : message);
        }
    }

    /**
     * 执行Script
     *
     * @param database 数据库
     * @param script 参数
     * @return 结果字符串
     */
    @Tool(name = "execute_script", value = "Execute a MongoDB shell script on the bound connection")
    public String executeScript(
            @P(name = "database", value = "MongoDB database name") String database,
            @P(name = "script", value = "MongoDB shell script") String script) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (StringUtil.isBlank(database)) {
            return "Database is required.";
        }
        if (StringUtil.isBlank(script)) {
            return "Script is required.";
        }
        try {
            return LLMDBToolsUtil.format(this.client.executeScript(database, script));
        } catch (Exception ex) {
            String message = ex.getMessage();
            return "Execution failed: " + (StringUtil.isBlank(message)
                    ? ex.getClass().getSimpleName() : message);
        }
    }

    /**
     * 获取example
     *
     * @return 结果字符串
     */
    @Tool(name = "mongo_examples", value = "Return MongoDB runCommand and shell syntax examples")
    public String example() {
        return LLMUtil.readLlmText("mongo_example.txt");
    }

    /**
     * 获取列表Databases
     *
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "mongo_list_databases", value = "List MongoDB databases on the bound connection")
    public String listDatabases(
            @P(name = "filter", value = "Optional case-insensitive database name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        try {
            return LLMDBToolsUtil.formatList("database", this.client.listDatabaseNames(), filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Collections
     *
     * @param database 数据库
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "mongo_list_collections", value = "List collections in a MongoDB database")
    public String listCollections(
            @P(name = "database", value = "MongoDB database name") String database,
            @P(name = "filter", value = "Optional case-insensitive collection name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (StringUtil.isBlank(database)) {
            return "Database is required.";
        }
        try {
            List<String> names = new ArrayList<>();
            for (MongoCollection collection : this.client.listCollections(database)) {
                names.add(collection.getName());
            }
            return LLMDBToolsUtil.formatList("collection", names, filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Buckets
     *
     * @param database 数据库
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "list_buckets", value = "List GridFS buckets in a MongoDB database")
    public String listBuckets(
            @P(name = "database", value = "MongoDB database name") String database,
            @P(name = "filter", value = "Optional case-insensitive bucket name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (StringUtil.isBlank(database)) {
            return "Database is required.";
        }
        try {
            List<String> names = new ArrayList<>();
            for (MongoBucket bucket : this.client.listBuckets(database)) {
                names.add(bucket.getName());
            }
            return LLMDBToolsUtil.formatList("bucket", names, filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Functions
     *
     * @param database 数据库
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "list_functions", value = "List stored JavaScript functions in a MongoDB database")
    public String listFunctions(
            @P(name = "database", value = "MongoDB database name") String database,
            @P(name = "filter", value = "Optional case-insensitive function name filter") String filter,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (StringUtil.isBlank(database)) {
            return "Database is required.";
        }
        try {
            List<String> names = new ArrayList<>();
            for (MongoFunction function : this.client.listFunctions(database)) {
                names.add(function.getName());
            }
            return LLMDBToolsUtil.formatList("function", names, filter, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取列表Users
     *
     * @param database 数据库
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    @Tool(name = "list_users", value = "List MongoDB users and roles without exposing passwords")
    public String listUsers(
            @P(name = "database", value = "MongoDB database name") String database,
            @P(name = "maxResults", value = "Maximum results, default 200 and capped at 1000") int maxResults) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (StringUtil.isBlank(database)) {
            return "Database is required.";
        }
        try {
            List<String> users = new ArrayList<>();
            for (MongoUser user : this.client.listUsers(database)) {
                StringBuilder roles = new StringBuilder();
                if (user.getRoles() != null) {
                    for (MongoUserRole role : user.getRoles()) {
                        if (!roles.isEmpty()) {
                            roles.append(',');
                        }
                        roles.append(role.getDb()).append('.').append(role.getRole());
                    }
                }
                users.add(user.getUser() + " | roles: " + roles);
            }
            return LLMDBToolsUtil.formatList("user", users, null, maxResults);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取服务端版本
     *
     * @return 获取到的服务端版本
     */
    @Tool(name = "mongo_get_server_version", value = "Get the MongoDB server version")
    public String getServerVersion() {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        try {
            return "serverVersion: " + this.client.selectVersion();
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 获取ping数据库
     *
     * @param database 数据库
     * @return 结果字符串
     */
    @Tool(name = "ping_database", value = "Check whether a MongoDB database responds to ping")
    public String pingDatabase(
            @P(name = "database", value = "MongoDB database name") String database) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (StringUtil.isBlank(database)) {
            return "Database is required.";
        }
        try {
            return "ping: " + this.client.ping(database);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    /**
     * 统计Collection
     *
     * @param database 数据库
     * @param collection 参数
     * @return 结果字符串
     */
    @Tool(name = "count_collection", value = "Count documents in a MongoDB collection using a read-only count command")
    public String countCollection(
            @P(name = "database", value = "MongoDB database name") String database,
            @P(name = "collection", value = "Collection name") String collection) {
        if (this.client == null) {
            return "Database client is unavailable.";
        }
        if (StringUtil.isBlank(database) || StringUtil.isBlank(collection)) {
            return "Database and collection are required.";
        }
        try {
            Document result = this.client.runCommand(database, new Document("count", collection));
            return result == null ? "OK" : result.toJson(JSON_SETTINGS);
        } catch (Exception ex) {
            return "Execution failed: " + ex.getMessage();
        }
    }

    @Override
    public String systemMessage(LLMExecutionMode executionMode) {
        String base = LLMUtil.readLlmText("mongo_tool.txt");
        String examples = LLMUtil.readLlmText("mongo_example.txt");
        String languageRule = LLMUtil.languageSystemMessage();
        String executionModeText = LLMUtil.executionSystemMessage(executionMode);
        return base + "\n\n" + examples + "\n\n" + languageRule + "\n\n" + executionModeText;
    }
}
