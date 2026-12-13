package cn.oyzh.easyshell.test.mongo;

import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.query.mongo.ShellMongoExecuteResult;
import cn.oyzh.easyshell.query.mongo.ShellMongoQueryUtil;
import cn.oyzh.fx.db.column.DBColumns;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 纯逻辑单测：查询页结果分类判定（无头，不依赖 JavaFX）。
 * 锁定"DDL/写入不弹结果 tab、查询才弹"的契约，防止 Mongo 控制器回归到
 * 按 isSuccess() 无条件开 tab 的缺陷（会显示一堆"表中无列"空 tab）。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ShellMongoQueryResultClassificationTest {

    /**
     * 成功但没有结果集列（DDL：createCollection/createIndex，或包装对象被过滤后的结果）不应弹 tab。
     */
    @Test
    public void ddlSuccessWithoutColumnsDoesNotOpenTab() {
        ShellMongoExecuteResult result = new ShellMongoExecuteResult();
        result.setSuccess(true);
        result.setMsg("ok");
        assertFalse("DDL 成功但无结果集列不应弹结果 tab", ShellMongoQueryUtil.hasQueryResult(result));
    }

    /**
     * 写入（insert/update/delete）只有 updateCount、无结果集列，不应弹 tab。
     */
    @Test
    public void writeWithUpdateCountDoesNotOpenTab() {
        ShellMongoExecuteResult result = new ShellMongoExecuteResult();
        result.setSuccess(true);
        result.setUpdateCount(1);
        assertFalse("写入只有影响行数不应弹结果 tab", ShellMongoQueryUtil.hasQueryResult(result));
    }

    /**
     * 失败结果不应弹 tab。
     */
    @Test
    public void failedResultDoesNotOpenTab() {
        ShellMongoExecuteResult result = new ShellMongoExecuteResult();
        result.setSuccess(false);
        result.setMsg("error");
        assertFalse("失败结果不应弹结果 tab", ShellMongoQueryUtil.hasQueryResult(result));
    }

    /**
     * null 结果不应弹 tab。
     */
    @Test
    public void nullResultDoesNotOpenTab() {
        assertFalse("null 结果不应弹结果 tab", ShellMongoQueryUtil.hasQueryResult(null));
    }

    /**
     * 成功且有结果集列（find 查询）应弹 tab。
     */
    @Test
    public void queryWithColumnsOpensTab() {
        ShellMongoExecuteResult result = new ShellMongoExecuteResult();
        result.setSuccess(true);
        MongoColumn column = new MongoColumn("name");
        DBColumns<MongoColumn> columns = new DBColumns<>();
        columns.add(column);
        MongoRecord record = new MongoRecord(columns);
        record.putValue(column, "alice");
        result.parseResult(List.of(record));
        assertTrue("查询有结果集列应弹结果 tab", ShellMongoQueryUtil.hasQueryResult(result));
    }
}
