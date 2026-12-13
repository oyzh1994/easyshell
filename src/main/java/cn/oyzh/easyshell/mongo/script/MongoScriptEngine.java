package cn.oyzh.easyshell.mongo.script;

import cn.oyzh.easyshell.mongo.script.function.MongoScriptBinDataFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptBinaryFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptCodeFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptISODateFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptInt32Function;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptLongFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptMaxKeyFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptMinKeyFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptNumberDecimalFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptObjectIdFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptRegexFunction;
import cn.oyzh.easyshell.mongo.script.function.MongoScriptTimestampFunction;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoDatabase;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;

import javax.script.Bindings;
import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptException;

/**
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptEngine {

    private final MongoClient mongoClient;

    /**
     * 构造MongoScriptEngine实例
     *
     * @param mongoClient mongo客户端
     */
    public MongoScriptEngine(MongoClient mongoClient) {
        this.mongoClient = mongoClient;
        this.initEngine();
    }

    private ScriptEngine engine;

    private Bindings bindings;

    /**
     * 初始化Engine
     */
    private void initEngine() {
        NashornScriptEngineFactory factory = new NashornScriptEngineFactory();
        this.engine = factory.getScriptEngine("--language=es6", "-scripting");
        this.bindings = this.engine.getBindings(ScriptContext.ENGINE_SCOPE);

        // 注入 MongoDB 特殊类型构造函数
        MongoScriptInt32Function int32 = new MongoScriptInt32Function();
        MongoScriptLongFunction longFn = new MongoScriptLongFunction();
        this.engine.put("Code", new MongoScriptCodeFunction());
        this.engine.put("Long", longFn);
        this.engine.put("Int32", int32);
        // mongosh 常用别名：NumberInt / NumberLong / BinData / Number
        this.engine.put("NumberInt", int32);
        this.engine.put("NumberLong", longFn);
        this.engine.put("BinData", new MongoScriptBinDataFunction());
        this.engine.put("Binary", new MongoScriptBinaryFunction());
        this.engine.put("ISODate", new MongoScriptISODateFunction());
        this.engine.put("ObjectId", new MongoScriptObjectIdFunction());
        this.engine.put("MinKey", new MongoScriptMinKeyFunction());
        this.engine.put("MaxKey", new MongoScriptMaxKeyFunction());
        this.engine.put("Timestamp", new MongoScriptTimestampFunction());
        this.engine.put("NumberDecimal", new MongoScriptNumberDecimalFunction());
        this.engine.put("MongoRegex", new MongoScriptRegexFunction());
    }

    /**
     * 获取Engine
     *
     * @return 获取到的Engine
     */
    public ScriptEngine getEngine() {
        return engine;
    }

    /**
     * 执行数据库处理
     *
     * @param dbName 数据库名称
     */
    public void db(String dbName) {
        // 注入包装后的 db 对象
        MongoDatabase database = this.mongoClient.getDatabase(dbName);
        this.bindings.put("db", new MongoScriptDatabase(database, this.mongoClient));
        this.engine.put("dbName", dbName);
    }

    /**
     * 获取eval
     *
     * @param script 参数
     * @return 处理结果
     * @throws ScriptException 异常
     */
    public Object eval(String script) throws ScriptException {
        return this.engine.eval(script);
    }

    /**
     * 放入
     *
     * @param key 键
     * @param val 值
     */
    public void put(String key, Object val) {
        this.engine.put(key, val);
    }
}
