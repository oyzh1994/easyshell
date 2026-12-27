package cn.oyzh.easyshell.db;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 重命名与重建式保存必须把 DDL 编排委托给 DBClient 的对象级能力，
 * 由客户端统一保证「先建后删 + 补偿」或单事务，避免失败时对象丢失。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class RenameRebuildSafetyTest {

    @Test
    public void triggerRenameDelegatesToClient() throws IOException {
        String body = methodBody(
                "src/main/java/cn/oyzh/easyshell/db/trigger/ShellTriggerTarget.java",
                "default void renameTrigger");
        assertTrue(body.contains("this.client().rebuildTrigger("));
        assertFalse("触发器重命名不得自己拼删建顺序", body.contains("rebuildCreateFirst"));
        assertFalse("触发器重命名不得直接先 drop", body.contains("this.dropTrigger(trigger);\n"));
    }

    @Test
    public void indexRenameDelegatesToClient() throws IOException {
        String body = methodBody(
                "src/main/java/cn/oyzh/easyshell/db/index/ShellIndexTarget.java",
                "default void renameIndex");
        assertTrue(body.contains("this.client().rebuildIndex("));
        assertFalse(body.contains("rebuildCreateFirst"));
    }

    @Test
    public void typeRenameDelegatesToClient() throws IOException {
        String body = methodBody(
                "src/main/java/cn/oyzh/easyshell/db/type/ShellTypeTarget.java",
                "default void renameType");
        assertTrue(body.contains("this.client().rebuildType("));
        assertFalse(body.contains("rebuildCreateFirst"));
        assertFalse(body.contains("this.dropType(oldName, objectType);\n"));
    }

    @Test
    public void designSavesDelegateToClient() throws IOException {
        assertDesignSafe("src/main/java/cn/oyzh/easyshell/tabs/db/ShellDBTriggerDesignTabController.java",
                "this.target.client().rebuildTrigger(");
        assertDesignSafe("src/main/java/cn/oyzh/easyshell/tabs/db/ShellDBIndexDesignTabController.java",
                "this.target.client().rebuildIndex(");
        assertDesignSafe("src/main/java/cn/oyzh/easyshell/tabs/db/ShellDBTypeDesignTabController.java",
                "this.target.client().rebuildType(");
    }

    @Test
    public void db2RoutineRenameUsesTransaction() throws IOException {
        String text = read("src/main/java/cn/oyzh/easyshell/db2/ShellDb2Client.java");
        assertTrue(text.contains("renameRoutineInTransaction"));
        String rename = methodBody("src/main/java/cn/oyzh/easyshell/db2/ShellDb2Client.java",
                "private void renameRoutineInTransaction");
        assertTrue(rename.contains("this.dropAndCreateRoutineInTransaction("));
        String txn = methodBody("src/main/java/cn/oyzh/easyshell/db2/ShellDb2Client.java",
                "private void dropAndCreateRoutineInTransaction");
        assertTrue(txn.contains("setAutoCommit(false)"));
        assertTrue(txn.contains("connection.commit()"));
        assertTrue(txn.contains("rollbackQuietly"));
        assertFalse(text.contains("dropSpecificRoutineBeforeRename"));
    }

    private static void assertDesignSafe(String path, String delegateCall) throws IOException {
        String body = methodBody(path, "private void doSave");
        assertTrue(path + " 缺少客户端重建委托", body.contains(delegateCall));
        assertFalse(path + " 不应自行编排删建", body.contains("rebuildCreateFirst"));
        assertFalse(path + " 不应自行编排删建", body.contains("rebuildDropFirst"));
    }

    private static String methodBody(String path, String signaturePrefix) throws IOException {
        String text = read(path);
        int start = text.indexOf(signaturePrefix);
        assertTrue(path + " / " + signaturePrefix + " 未找到", start >= 0);
        int open = text.indexOf('{', start);
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return text.substring(open, i + 1);
                }
            }
        }
        throw new IllegalStateException("方法体未闭合: " + signaturePrefix);
    }

    private static String read(String path) throws IOException {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }
}
