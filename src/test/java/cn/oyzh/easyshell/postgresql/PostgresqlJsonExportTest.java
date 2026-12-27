package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.data.db.file.ShellDBJsonTypeFileWriter;
import cn.oyzh.easyshell.data.postgresql.file.ShellPostgresqlDataFormatter;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataJsonTypeFileReader;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import java.io.File;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * PostgresqlJsonExportTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class PostgresqlJsonExportTest {

    static {
        DBColumnFieldManager.registerInitializer(DBDialect.POSTGRESQL, ShellPostgresqlColumnUtil::init);
    }

    /**
     * 执行escapesJsonpathByteaStrings处理
     *
     * @throws Exception 异常
     */
    @Test
    public void escapesJsonpathAndByteaStrings() throws Exception {
        PostgresqlColumn jsonpath = column("c_jsonpath", "JSONPATH");
        PostgresqlColumn bytea = column("c_bytea", "BYTEA");
        DBColumns<PostgresqlColumn> columns = new DBColumns<>(List.of(jsonpath, bytea));
        Map<String, Object> record = new LinkedHashMap<>();
        record.put("c_jsonpath", "$.\"row10\".\"name\"");
        record.put("c_bytea", "\\xD3D94468");

        File file = File.createTempFile("postgresql-json-export-", ".json");
        try {
            DBDataExportConfig config = new DBDataExportConfig();
            try (ShellDBJsonTypeFileWriter writer = new ShellDBJsonTypeFileWriter(
                    file.getAbsolutePath(), config, columns,
                new ShellPostgresqlDataFormatter())) {
                writer.writeHeader();
                writer.writeRecord(record);
                writer.writeTrial();
            }
            JSONArray rows = JSON.parseArray(Files.readString(file.toPath()));
            assertEquals("$.\"row10\".\"name\"", rows.getJSONObject(0).getString("c_jsonpath"));
            assertEquals("\\xD3D94468", rows.getJSONObject(0).getString("c_bytea"));

            try (DBDataJsonTypeFileReader reader = new DBDataJsonTypeFileReader(file, new DBDataImportConfig())) {
                Map<String, Object> imported = reader.readRecords(1).get(0);
                assertEquals("$.\"row10\".\"name\"", imported.get("c_jsonpath"));
                assertEquals("\\xD3D94468", imported.get("c_bytea"));
            }
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @return 处理结果
     */
    private static PostgresqlColumn column(String name, String type) {
        PostgresqlColumn column = new PostgresqlColumn(name);
        column.setType(type);
        column.setSchema("demo");
        column.setTableName("dt_demo_misc");
        return column;
    }
}
