package cn.oyzh.easyshell.db;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 索引/触发器设计页保存语义守卫。
 * <p>
 * 定义里改了名称 = 新建一个对象：原对象保持不变，本地对象不改名，也不发事件刷新列表；
 * 同名定义修改仍由 DBClient 安全重建；新建仍发布新增事件。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class DefinitionSaveRefreshTest {

    private static final String INDEX_CONTROLLER =
            "src/main/java/cn/oyzh/easyshell/tabs/db/ShellDBIndexDesignTabController.java";

    private static final String TRIGGER_CONTROLLER =
            "src/main/java/cn/oyzh/easyshell/tabs/db/ShellDBTriggerDesignTabController.java";

    /**
     * 索引定义里改名按新建处理，不重建原索引，也不刷新列表。
     */
    @Test
    public void indexDefinitionRenameCreatesNewObject() throws IOException {
        String body = methodBody(INDEX_CONTROLLER, "private void doSave");
        assertDefinitionRenameCreatesNew(body, "indexName",
                "this.target.client().rebuildIndex(this.index, indexName, definition);",
                "this.refreshIndexInfo(indexName);",
                "ShellDBIndexEventUtil.indexAlerted",
                "ShellDBIndexEventUtil.indexAdded(this.target, this.index);");
    }

    /**
     * 触发器定义里改名按新建处理，不重建原触发器，也不刷新列表。
     */
    @Test
    public void triggerDefinitionRenameCreatesNewObject() throws IOException {
        String body = methodBody(TRIGGER_CONTROLLER, "private void doSave");
        assertDefinitionRenameCreatesNew(body, "triggerName",
                "this.target.client().rebuildTrigger(this.trigger, triggerName, definition);",
                "this.refreshTriggerInfo(triggerName);",
                "ShellDBTriggerEventUtil.triggerAlerted",
                "ShellDBTriggerEventUtil.triggerAdded(this.target, this.trigger);");
        // 先删后建的旧判定只用于同名重建，不再参与改名分支
        assertFalse(read(TRIGGER_CONTROLLER)
                .contains("requiresDropBeforeCreate(sqlList, this.trigger.getName())"));
    }

    /**
     * 校验「定义改名 -> 新建对象」的四项要点。
     *
     * @param body          doSave 方法体
     * @param nameVar       定义中解析出的名称变量
     * @param rebuildCall   同名重建委托
     * @param refreshCall   本地对象信息同步
     * @param alertedCall   结构变更事件
     * @param addedCall     新增事件
     */
    private static void assertDefinitionRenameCreatesNew(String body, String nameVar,
                                                         String rebuildCall, String refreshCall,
                                                         String alertedCall, String addedCall) {
        // 1. 改名判定：解析到名称且与保存前原名称不同
        assertTrue("缺少改名判定", Pattern.compile(
                "boolean nameChanged\\s*=\\s*StringUtil\\.isNotBlank\\(" + Pattern.quote(nameVar) + "\\)"
                        + "\\s*&&\\s*!StringUtil\\.equalsIgnoreCase\\(oldName,\\s*"
                        + Pattern.quote(nameVar) + "\\)\\s*;").matcher(body).find());
        assertTrue("原名称必须在改名判定前捕获",
                body.indexOf("String oldName = this.")
                        < body.indexOf("boolean nameChanged"));

        // 2. 只有同名修改才走重建；改名不做先删后建
        int rebuildGuard = body.indexOf(
                "if (!newData && !nameChanged && this.needDropBeforeSave(sqlList)) {");
        assertTrue("重建必须由 !nameChanged 守卫", rebuildGuard >= 0);
        assertTrue("重建调用必须放在守卫分支内",
                body.indexOf(rebuildCall, rebuildGuard) > rebuildGuard);

        // 3. 改名不同步本地对象名称，也不发结构变更事件
        int guard = body.indexOf("if ((newData || !nameChanged)");
        if (guard < 0) {
            guard = body.indexOf("if (newData || !nameChanged) {");
        }
        assertTrue("本地对象同步必须由 newData || !nameChanged 守卫", guard >= 0);
        assertTrue("同步调用必须放在守卫分支内",
                body.indexOf(refreshCall, guard) > guard);
        // DuckDB 改名走原地 RENAME 分支，允许同步本地名称；其余方言改名新建不得改本地对象
        String renameBody = body;
        int duckdbBranch = body.indexOf("this.getDialect() == DBDialect.DUCKDB");
        if (duckdbBranch >= 0) {
            int branchEnd = body.indexOf("} else {", duckdbBranch);
            if (branchEnd > duckdbBranch) {
                renameBody = body.substring(0, duckdbBranch) + body.substring(branchEnd);
            }
        }
        assertFalse("doSave 不应直接改本地对象名称", renameBody.contains(".setName("));
        assertFalse("定义改名不应发布结构变更事件", body.contains(alertedCall));

        // 4. 新建仍走新增事件
        assertTrue("新建仍应发布新增事件", body.contains(addedCall));
    }

    /**
     * 读取指定方法的方法体
     *
     * @param path            源码路径
     * @param signaturePrefix 方法签名前缀
     * @return 方法体
     * @throws IOException IO 异常
     */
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
