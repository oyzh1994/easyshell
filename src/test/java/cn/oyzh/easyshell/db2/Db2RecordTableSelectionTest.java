package cn.oyzh.easyshell.db2;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * DB2 结果表格选中行时不整表刷新。
 * <p>
 * 点击查询结果最后一行时，选中监听如果调用 {@code recordTable.refresh()}，
 * 异步重建单元格会与 VirtualFlow 布局竞争，偶发只剩选中行可见、垂直滚动条消失
 * （数据仍在 items 中）。这里守住这一行为，避免后续改动重新引入。
 *
 * @since 2026-11-30
 *
 * @author oyzh
 */
public class Db2RecordTableSelectionTest {

    /**
     * 涉及记录表格的三个统一控制器
     */
    private static final List<String> CONTROLLERS = List.of(
            "src/main/java/cn/oyzh/easyshell/tabs/db/query/ShellDBQuerySelectTabController.java",
            "src/main/java/cn/oyzh/easyshell/tabs/db/record/ShellDBRecordTabController.java"
    );

    /**
     * 提取 selectedItemChanged 监听器代码块
     *
     * @param source 来源
     */
    private static String selectionListenerBlock(String source) {
        int start = source.indexOf("this.recordTable.selectedItemChanged(");
        assertTrue("未找到 selectedItemChanged 监听器", start >= 0);
        int open = source.indexOf('{', start);
        assertTrue("未找到监听器代码块", open >= 0);
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(open, i + 1);
                }
            }
        }
        throw new AssertionError("Listener block is not closed");
    }

    /**
     * 执行selecting记录DoesNotRefreshWhole表处理
     *
     * @throws IOException 异常
     */
    @Test
    public void selectingRecordDoesNotRefreshWholeTable() throws IOException {
        for (String path : CONTROLLERS) {
            String source = Files.readString(Path.of(path));
            String block = selectionListenerBlock(source);
            // 去掉解释性注释后再检查实际代码
            String code = block.replaceAll("(?m)^\\s*//.*$", "");
            assertTrue(path + " 选中行时应标记为可编辑", code.contains("setEditable(true)"));
            assertFalse(path + " 选中行时不应整表刷新", code.contains("refresh()"));
        }
    }
}
