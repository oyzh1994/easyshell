package cn.oyzh.easyshell.oracle;

import cn.oyzh.easyshell.data.db.file.ShellDBSqlTypeFileWriter;
import cn.oyzh.easyshell.data.oracle.file.ShellOracleDataFormatter;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.oracle.object.OracleRecord;
import cn.oyzh.easyshell.util.oracle.ShellOracleDataUtil;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.sql.rowset.serial.SerialClob;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * OracleSqlLargeValueExportTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-25
 */
public class OracleSqlLargeValueExportTest {

    /**
     * 执行writesClobAsPlsqlVariable处理
     *
     * @throws Exception 异常
     */
    @Test
    public void writesClobAsPlsqlVariable() throws Exception {
        Path file = Files.createTempFile("oracle-large-clob-", ".sql");
        OracleColumn column = new OracleColumn("C_CLOB");
        column.setTableName("T_LARGE");
        column.setPosition(1);
        column.setType("CLOB");
        DBColumns<OracleColumn> columns = new DBColumns<>(List.of(column));
        DBDataExportConfig config = new DBDataExportConfig();
        Map<String, Object> record = new HashMap<>();
        record.put("C_CLOB", new SerialClob("x".repeat(5000).toCharArray()));
        try (ShellDBSqlTypeFileWriter writer = new ShellDBSqlTypeFileWriter(
                file.toString(), config, columns,
            new ShellOracleDataFormatter())) {
            writer.setTable("T_LARGE");
            writer.writeRecord(record);
        }
        String sql = Files.readString(file);
        assertTrue(sql.contains("DECLARE"));
        assertTrue(sql.contains("TO_CLOB("));
        assertFalse(sql.contains("'" + "x".repeat(4001)));
    }

    /**
     * 执行buildsDump插入PlsqlVariable处理
     */
    @Test
    public void buildsDumpInsertWithPlsqlVariable() {
        OracleColumn id = new OracleColumn("ID");
        id.setTableName("T_LARGE");
        id.setPosition(1);
        id.setType("NUMBER(19)");
        OracleColumn clob = new OracleColumn("C_CLOB");
        clob.setTableName("T_LARGE");
        clob.setPosition(2);
        clob.setType("CLOB");
        DBColumns<OracleColumn> columns = new DBColumns<>(List.of(id, clob));
        OracleRecord record = new OracleRecord(columns);
        record.putValue("ID", 1);
        record.putValue("C_CLOB", "C".repeat(4000));

        String sql = ShellOracleDataUtil.toInsertSql(columns, record, true);

        assertTrue(sql.contains("DECLARE"));
        assertTrue(sql.contains("TO_CLOB("));
        assertFalse(sql.contains("'" + "C".repeat(4000) + "'"));
    }
}
