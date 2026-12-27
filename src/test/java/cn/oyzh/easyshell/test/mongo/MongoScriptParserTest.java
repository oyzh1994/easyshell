package cn.oyzh.easyshell.test.mongo;

import cn.oyzh.easyshell.mongo.script.MongoScriptParser;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * MongoScriptParserTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class MongoScriptParserTest {

    /**
     * 执行parsesIndentedStatements处理
     */
    @Test
    public void parsesIndentedStatements() {
        String script = """
                db.getCollection('users').find();
                    db.getCollection('users').countDocuments({status: 'active'});
                """;

        List<String> statements = MongoScriptParser.getParser(script).parseScript();

        assertEquals(2, statements.size());
        assertEquals("db.getCollection('users').find();", statements.get(0));
        assertEquals("    db.getCollection('users').countDocuments({status: 'active'});", statements.get(1));
    }

    /**
     * 执行keepsMultilineStatementTogether处理
     */
    @Test
    public void keepsMultilineStatementTogether() {
        String script = """
                db.getCollection('users').aggregate([
                    {$match: {status: 'active'}},
                    {$group: {_id: '$city', total: {$sum: 1}}}
                ]);
                """;

        List<String> statements = MongoScriptParser.getParser(script).parseScript();

        assertEquals(1, statements.size());
        assertTrue(statements.getFirst().startsWith("db.getCollection('users').aggregate(["));
        assertTrue(statements.getFirst().endsWith("]);"));
    }

    /**
     * 执行ignoresStatementsThatAreNotMongo数据库Commands处理
     */
    @Test
    public void ignoresStatementsThatAreNotMongoDbCommands() {
        String script = """
                use users;
                show collections;
                """;

        assertTrue(MongoScriptParser.getParser(script).parseScript().isEmpty());
    }

    /**
     * mongosh 初始化脚本用 const alias = db.getSiblingDB('x') 声明别名，
     * 行首 alias.<collection> 应展开为 db.getSiblingDB('x').getCollection('<collection>')。
     */
    @Test
    public void expandsSiblingAliasAndCollectionShorthand() {
        String script = """
                const demo = db.getSiblingDB('demo');
                demo.dropDatabase();
                demo.createCollection('users');
                demo.users.createIndex({email: 1}, {unique: true, name: 'uk'});
                """;

        List<String> statements = MongoScriptParser.getParser(script).parseScript();

        assertEquals(3, statements.size());
        assertEquals("db.getSiblingDB('demo').dropDatabase();", statements.get(0));
        assertEquals("db.getSiblingDB('demo').createCollection('users');", statements.get(1));
        assertTrue(statements.get(2).startsWith("db.getSiblingDB('demo').getCollection('users').createIndex("));
    }

    /**
     * 多个别名分别展开到各自数据库，字符串字面量里的别名不被误改。
     */
    @Test
    public void expandsMultipleAliasesAndKeepsStringLiterals() {
        String script = """
                const a = db.getSiblingDB('demo');
                const b = db.getSiblingDB('demo_complex');
                b.complex_types.insertOne({event: 'a.created', name: 'x'});
                """;

        List<String> statements = MongoScriptParser.getParser(script).parseScript();

        assertEquals(1, statements.size());
        assertTrue(statements.get(0).contains("db.getSiblingDB('demo_complex').getCollection('complex_types')"));
        assertTrue(statements.get(0).contains("'a.created'"));
    }

    /**
     * system.js 集合名含点号，应合并为 getCollection('system.js')。
     */
    @Test
    public void handlesSystemJsCollection() {
        String script = """
                db.system.js.insertOne({_id: 'fn', value: 1});
                """;

        List<String> statements = MongoScriptParser.getParser(script).parseScript();

        assertEquals(1, statements.size());
        assertTrue(statements.get(0).startsWith("db.getCollection('system.js').insertOne("));
    }

    /**
     * 函数体内含分号时，不应提前截断语句。
     */
    @Test
    public void keepsFunctionBodySemicolonTogether() {
        String script = """
                db.system.js.insertOne({
                    value: function (a, b) {
                        return a + b;
                    }
                });
                db.users.find();
                """;

        List<String> statements = MongoScriptParser.getParser(script).parseScript();

        assertEquals(2, statements.size());
        assertTrue(statements.get(0).startsWith("db.getCollection('system.js').insertOne("));
        assertTrue(statements.get(0).contains("return a + b;"));
        assertEquals("db.getCollection('users').find();", statements.get(1));
    }
}
