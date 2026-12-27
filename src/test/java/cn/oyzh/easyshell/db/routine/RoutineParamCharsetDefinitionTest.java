package cn.oyzh.easyshell.db.routine;

import cn.oyzh.easyshell.mysql.object.MysqlRoutineParam;
import cn.oyzh.easyshell.util.mysql.ShellMysqlColumnUtil;
import cn.oyzh.easyshell.util.mariadb.ShellMariadbColumnUtil;
import cn.oyzh.easyshell.mariadb.object.MariadbRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * MySQL/MariaDB 存储例程参数的类型长度与字符集定义测试。
 *
 * <p>字符串/二进制类型未填长度时必须回退推荐长度，否则会生成服务端不接受的
 * {@code VARCHAR CHARACTER SET ...}；字符集与排序规则按例程参数语法生成
 * {@code CHARACTER SET '名称' COLLATE '名称'}。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class RoutineParamCharsetDefinitionTest {

    @BeforeClass
    public static void initFields() {
        DBColumnFieldManager.registerInitializer(DBDialect.MYSQL, ShellMysqlColumnUtil::init);
        DBColumnFieldManager.registerInitializer(DBDialect.MARIADB, ShellMariadbColumnUtil::init);
    }

    @Test
    public void mysqlParamUsesQuotedCharacterSetAndCollation() {
        MysqlRoutineParam param = new MysqlRoutineParam();
        param.setName("a");
        param.setType("VARCHAR");
        param.setCharset("utf8mb4");
        param.setCollation("utf8mb4_bin");

        String definition = param.getDefinition(false);

        assertTrue(definition, definition.contains("VARCHAR (255)"));
        assertTrue(definition, definition.contains("CHARACTER SET 'UTF8MB4'"));
        assertTrue(definition, definition.contains("COLLATE 'UTF8MB4_BIN'"));
        assertFalse(definition, definition.contains(" CHARSET "));
    }

    @Test
    public void mariadbParamUsesQuotedCharacterSetAndCollation() {
        MariadbRoutineParam param = new MariadbRoutineParam();
        param.setName("a");
        param.setType("VARCHAR");
        param.setCharset("BIG5");
        param.setCollation("BIG5_CHINESE_CI");

        String definition = param.getDefinition(false);

        assertTrue(definition, definition.contains("VARCHAR (255)"));
        assertTrue(definition, definition.contains("CHARACTER SET 'BIG5'"));
        assertTrue(definition, definition.contains("COLLATE 'BIG5_CHINESE_CI'"));
        assertFalse(definition, definition.contains(" CHARSET "));
    }
}
