package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.param.*;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTriggers;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

public class ShellDerbyEmbeddedSmokeTest {

    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
    }

    private static ShellConnect connect(Path dir) {
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-embedded-smoke");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(dir.toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(10);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        return connect;
    }

    @Test
    public void embeddedSmoke() throws Throwable {
        Path dir = Files.createTempDirectory("derby-embedded-smoke-").resolve("db");
        ShellDerbyClient client = new ShellDerbyClient(connect(dir));
        client.start(10000);
        try {
            System.out.println("product=" + client.selectProduct());
            System.out.println("schemas=" + client.selectSchemas(null).stream().map(s -> s.getName()).toList());
            client.executeSqlSimple(null, "APP", "CREATE TABLE T1 (ID INT NOT NULL PRIMARY KEY, NAME VARCHAR(20) NOT NULL, AMT DECIMAL(10,2) DEFAULT 0, CALC INT GENERATED ALWAYS AS (ID + 1), CONSTRAINT CK_AMT CHECK (AMT >= 0))");
            System.out.println("tables=" + client.selectTables(new DBTableSelectParam(null, "APP")).stream().map(t -> t.getName()).toList());
            System.out.println("columns=" + client.selectColumns(new DBColumnSelectParam(null, "APP", "T1")).stream().map(c -> c.getName() + ":" + c.getType() + "(" + c.getSize() + "," + c.getDigits() + ") nn=" + !c.isNullable() + " pk=" + c.isPrimaryKey() + " def=" + c.getDefaultValueString() + " gen=" + c.isGenerated() + ":" + c.getGeneratedExpression()).toList());
            System.out.println("checks=" + client.selectChecks(new DBCheckSelectParam(null, "APP", "T1")).stream().map(c -> c.getName() + ":" + c.getClause()).toList());
            System.out.println("indexes=" + client.selectIndexes(new DBIndexSelectParam(null, "APP", null)).stream().map(i -> i.getName() + " on " + i.getTableName() + " def=" + i.getDefinition()).toList());
            System.out.println("showCreate=" + client.showCreate(null, "APP", "T1"));
        } finally {
            client.close();
        }
    }
}
