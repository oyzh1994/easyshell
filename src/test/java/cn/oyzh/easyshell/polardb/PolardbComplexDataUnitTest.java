package cn.oyzh.easyshell.polardb;

import cn.oyzh.easyshell.data.polardb.ShellPolardbDataImportHelper;
import cn.oyzh.easyshell.polardb.object.PolardbColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.polardb.object.PolardbRecord;
import cn.oyzh.easyshell.util.polardb.ShellPolardbColumnUtil;
import cn.oyzh.easyshell.util.db.ShellDBSetValueUtil;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * PolarDB 复杂字段参数化回归测试。
 */
public class PolardbComplexDataUnitTest {

    /**
     * 初始化测试环境
     */
    @Before
    public void setUp() {
        ShellPolardbColumnUtil.init();
    }

    /**
     * 执行字符串Put值Keeps列Metadata处理
     */
    @Test
    public void stringPutValueKeepsColumnMetadata() {
        PolardbColumn point = column("c_point", "POINT", "complex_types");
        PolardbRecord record = new PolardbRecord(new DBColumns<>(List.of(point)));
        record.putValue("c_point", "POINT(1 2)");

        assertTrue(record.getRecordData().isTypeGeometry("c_point"));
    }

    /**
     * 执行parsesGenerated列Storage处理
     */
    @Test
    public void parsesGeneratedColumnStorage() {
        PolardbColumn virtual = column("c_virtual", "VARCHAR(100)", "complex_types");
        virtual.parseExtra("VIRTUAL GENERATED");
        PolardbColumn stored = column("c_stored", "VARCHAR(100)", "complex_types");
        stored.parseExtra("STORED GENERATED");
        PolardbColumn defaultGenerated = column("c_created", "TIMESTAMP", "complex_types");
        defaultGenerated.parseExtra("DEFAULT_GENERATED on update CURRENT_TIMESTAMP");

        assertTrue(virtual.isGenerated());
        assertTrue(virtual.isVirtual());
        assertTrue(stored.isGenerated());
        assertFalse(stored.isVirtual());
        assertFalse(defaultGenerated.isGenerated());
        assertFalse(virtual.supportDefaultValue());
    }

    /**
     * 执行tinyIntOneFormatsAsBoolean处理
     */
    @Test
    public void tinyIntOneFormatsAsBoolean() {
        PolardbColumn tinyInt = column("c_bool", "TINYINT(1)", "complex_types");
        PolardbColumn booleanColumn = column("c_bool_alias", "BOOLEAN", "complex_types");
        PolardbColumn boolColumn = column("c_bool_alias2", "BOOL", "complex_types");

        assertTrue(tinyInt.supportBoolean());
        assertTrue(booleanColumn.supportBoolean());
        assertTrue(boolColumn.supportBoolean());
    }

    /**
     * 执行importSQLRestoresSpecialLiteralsSkipsGeneratedColumns处理
     *
     * @throws Exception 异常
     */
    @Test
    public void importSqlRestoresSpecialLiteralsAndSkipsGeneratedColumns() throws Exception {
        PolardbColumn id = column("id", "BIGINT", "complex_types");
        PolardbColumn bit = column("c_bit", "BIT(13)", "complex_types");
        PolardbColumn bool = column("c_bool", "TINYINT(1)", "complex_types");
        PolardbColumn json = column("c_json", "JSON", "complex_types");
        PolardbColumn point = column("c_point", "POINT", "complex_types");
        PolardbColumn generated = column("c_virtual", "VARCHAR(100)", "complex_types");
        generated.parseExtra("VIRTUAL GENERATED");

        DBColumns<PolardbColumn> columns = new DBColumns<>(List.of(id, bit, bool, json, point, generated));
        PolardbRecord record = new PolardbRecord(columns);
        record.putValue("id", "1");
        record.putValue("c_bit", "b'0001101000101011'");
        record.putValue("c_bool", "true");
        record.putValue("c_json", "{\"name\":\"张三\",\"quote\":\"a\\\"b\"}");
        record.putValue("c_point", "ST_GeomFromText('POINT(1 2)')");
        record.putValue("c_virtual", "ignored");

        DBDataImportConfig config = new DBDataImportConfig();
        assertFalse(record.getRecordData().columns().contains("c_virtual"));
        assertTrue(record.getProperty("c_virtual").isReadonly());
        String sql = ShellPolardbDataImportHelper.toInsertSql(columns, List.of(record), config).get(0);
        assertTrue(sql, sql.contains("b'1101000101011'"));
        assertTrue(sql, !sql.contains("'true'"));
        assertTrue(sql, sql.contains("ST_GeomFromText('POINT(1 2)')"));
        assertTrue(sql, sql.contains("\\\\"));
        assertFalse(sql, sql.contains("c_virtual"));
    }

    /**
     * 执行distinguishesEnumSetSelection值列表处理
     *
     * @throws Exception 异常
     */
    @Test
    public void distinguishesEnumAndSetSelectionValues() throws Exception {
        PolardbColumn enumColumn = column("c_enum", "ENUM('red','green','blue')", "complex_types");
        PolardbColumn setColumn = column("c_set", "SET('red','green','blue')", "complex_types");

        assertTrue(enumColumn.isEnumType());
        assertFalse(enumColumn.isSetType());
        assertFalse(setColumn.isEnumType());
        assertTrue(setColumn.isSetType());
        assertEquals(List.of("red", "blue"), ShellDBSetValueUtil.parseValues("red,blue"));
        assertEquals("red,green,blue",
                ShellDBSetValueUtil.joinValues(List.of("red", "green", "blue")));

        String nodeUtil = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/util/polardb/ShellPolardbNodeUtil.java"));
        assertTrue(nodeUtil.contains("column.isSetType()"));
        assertTrue(nodeUtil.contains("new ShellDBSetTextFiled(column.getValueList())"));
    }

    /**
     * 设置PopupUsesCheckBoxes
     *
     * @throws Exception 异常
     */
    @Test
    public void setPopupUsesCheckBoxes() throws Exception {
        String fxml = Files.readString(Path.of(
                "src/main/resources/popups/db/shellDBSetPopup.fxml"));
        String controller = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/popups/db/ShellDBSetPopupController.java"));
        assertTrue(fxml.contains("fx:id=\"listView\""));
        assertTrue(controller.contains("FXListView<FXCheckBox>"));
        assertTrue(controller.contains("checkBox.isSelected()"));
    }

    /**
     * 获取列
     *
     * @param name 名称
     * @param type 类型
     * @param tableName 表名称
     * @return 处理结果
     */
    private static PolardbColumn column(String name, String type, String tableName) {
        PolardbColumn column = new PolardbColumn(name);
        column.setType(type);
        column.setTableName(tableName);
        return column;
    }
}
