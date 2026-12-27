package cn.oyzh.easyshell.tabs;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/**
 * 设计页补全上下文架构测试。
 *
 * <p>视图、函数、过程、事件等设计页的「定义」编辑器就是查询编辑器，
 * 但页面没有查询页目标。经验证：不绑定上下文时补全只提示关键字，
 * 表名、视图名等对象永远搜不到（用户反馈事件设计页 {@code INSERT INTO t_} 只出现函数名）。
 *
 * <p>判定按 FXML 走而不是按控制器字段：控制器常把编辑器声明成 {@code Editor}
 * （实际类型仍是方言查询编辑器），只看字段类型会漏掉这些页面。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class DesignTabCompletionArchitectureTest {

    /**
     * 设计页 FXML 目录
     */
    private static final Path ROOT = Paths.get("src/main/resources/tabs");

    /**
     * 控制器声明
     */
    private static final Pattern CONTROLLER = Pattern.compile("fx:controller=\"([^\"]+)\"");

    /**
     * FXML 中查询编辑器控件的 fx:id，形如 {@code <ShellXxxQueryEditor fx:id="definition" ...>}。
     * 标签名与 fx:id 的相对位置不固定，因此在单个标签片段内分别取两者。
     */
    private static final Pattern QUERY_EDITOR_NODE = Pattern.compile(
            "<([A-Za-z0-9_.]*QueryEditor)\\b([^>]*)>");

    /**
     * 控件 fx:id
     */
    private static final Pattern FX_ID = Pattern.compile("fx:id=\"([^\"]+)\"");

    /**
     * 所有使用查询编辑器的设计页，其每个编辑器都必须绑定补全上下文。
     * <p>
     * 仅判断控制器源码「包含 bindCompletion(」不够：一个设计页可能有多个 SQL 编辑器
     * （如 SQLite 函数页的 expression/definition/generatedExpression），只绑其中一个，
     * 默认显示或可切换到的那个编辑器仍会只提示关键字、搜不到表与视图。
     *
     * @throws Exception 异常
     */
    @Test
    public void designPagesBindCompletion() throws Exception {
        assertTrue("设计页 FXML 目录不存在: " + ROOT.toAbsolutePath(), Files.isDirectory(ROOT));
        List<String> violations = new ArrayList<>();
        List<String> controllers = new ArrayList<>();
        int editorCount = 0;
        try (Stream<Path> paths = Files.walk(ROOT)) {
            for (Path path : paths.filter(Files::isRegularFile)
                    .filter(item -> item.getFileName().toString().endsWith(".fxml"))
                    .filter(item -> item.getFileName().toString().endsWith("DesignTab.fxml"))
                    .toList()) {
                String fxml = stripComments(Files.readString(path));
                // 只有把查询编辑器当「定义」编辑器用的设计页才需要补全上下文
                if (!fxml.contains("QueryEditor")) {
                    continue;
                }
                Matcher matcher = CONTROLLER.matcher(fxml);
                assertTrue(path + " 缺少 fx:controller", matcher.find());
                Path controller = Paths.get("src/main/java")
                        .resolve(matcher.group(1).replace('.', '/') + ".java");
                assertTrue("控制器源码不存在: " + controller, Files.isRegularFile(controller));
                controllers.add(controller.getFileName().toString());
                String controllerSource = stripComments(Files.readString(controller));

                // 逐个 FXML 编辑器检查：其 fx:id 对应的控制器字段必须被 bindCompletion 绑定
                Matcher nodeMatcher = QUERY_EDITOR_NODE.matcher(fxml);
                while (nodeMatcher.find()) {
                    Matcher idMatcher = FX_ID.matcher(nodeMatcher.group(2));
                    if (!idMatcher.find()) {
                        continue;
                    }
                    String field = idMatcher.group(1);
                    editorCount++;
                    if (!isFieldBound(controllerSource, field)) {
                        violations.add(controller + " 编辑器字段 [" + field + "] 未绑定补全上下文");
                    }
                }
            }
        }
        // 统一视图页由 Target 动态创建编辑器，FXML 不直接声明 QueryEditor，单独纳入守卫
        Path viewFxml = Paths.get("src/main/resources/tabs/db/view/shellDBViewDesignTab.fxml");
        String viewContent = stripComments(Files.readString(viewFxml));
        Matcher viewMatcher = CONTROLLER.matcher(viewContent);
        assertTrue("统一视图设计页缺少 fx:controller", viewMatcher.find());
        Path viewController = Paths.get("src/main/java")
                .resolve(viewMatcher.group(1).replace('.', '/') + ".java");
        assertTrue("统一视图控制器源码不存在: " + viewController, Files.isRegularFile(viewController));
        controllers.add(viewController.getFileName().toString());
        if (!stripComments(Files.readString(viewController)).contains("bindViewCompletion(")) {
            violations.add(viewController.toString());
        }
        Path viewTarget = Paths.get("src/main/java/cn/oyzh/easyshell/db/view/ShellViewTarget.java");
        assertTrue("ShellViewTarget 未绑定补全上下文",
                stripComments(Files.readString(viewTarget)).contains("bindCompletion("));
        for (String name : List.of("shellDBFunctionDesignTab.fxml", "shellDBProcedureDesignTab.fxml")) {
            Path routineFxml = Paths.get("src/main/resources/tabs/db/routine").resolve(name);
            String content = stripComments(Files.readString(routineFxml));
            Matcher matcher = CONTROLLER.matcher(content);
            assertTrue(name + " 缺少 fx:controller", matcher.find());
            Path controller = Paths.get("src/main/java")
                    .resolve(matcher.group(1).replace('.', '/') + ".java");
            assertTrue("统一例程设计页控制器源码不存在: " + controller, Files.isRegularFile(controller));
            controllers.add(controller.getFileName().toString());
            assertTrue(controller + " 未绑定补全上下文",
                    stripComments(Files.readString(controller)).contains("bindRoutineCompletion("));
        }
        Path routineTarget = Paths.get("src/main/java/cn/oyzh/easyshell/db/routine/ShellRoutineTarget.java");
        assertTrue("ShellRoutineTarget 未绑定补全上下文",
                stripComments(Files.readString(routineTarget)).contains("bindCompletion("));
        assertTrue("守卫未扫描到任何设计页，可能已失效: " + controllers, controllers.size() >= 4);
        // 特性包重构后仅部分设计页 FXML 直接声明方言 QueryEditor（其余用统一 Editor 由 Target 动态创建），
        // 当前实际扫描到 4 个 FXML 文件、3 个直接声明的 QueryEditor；这里只防止正则或扫描路径整体失效。
        assertTrue("守卫扫描到的查询编辑器过少，正则或扫描路径可能已失效: " + editorCount, editorCount >= 3);
        assertTrue("设计页的 SQL 编辑器未绑定补全上下文（补全将只有关键字）:\n"
                + String.join("\n", violations), violations.isEmpty());
    }

    /**
     * 判断控制器里指定字段是否调用了 bindCompletion。
     * <p>
     * H2 等方言把编辑器声明成 Editor 类型，FXML 的 fx:id 仍与字段名一致，
     * 绑定形如 {@code this.source.bindCompletion(...)} 或 {@code editor.bindCompletion(...)}，
     * 这里按 {@code <字段>.bindCompletion(} 匹配即可，不依赖字段声明类型。
     *
     * @param controllerSource 控制器源码（已去注释）
     * @param field            编辑器字段名
     * @return 已绑定返回 true
     */
    private static boolean isFieldBound(String controllerSource, String field) {
        String f = Pattern.quote(field);
        // 形态一：this.<field>.bindCompletion(...) / <field>.bindCompletion(...)
        if (Pattern.compile("\\b" + f + "\\s*\\.\\s*bindCompletion\\s*\\(")
                .matcher(controllerSource).find()) {
            return true;
        }
        // 形态二：ShellH2QueryUtil.bindCompletion(this.<field>, ...) —— 编辑器作为静态工具方法首参
        if (Pattern.compile("bindCompletion\\s*\\(\\s*(this\\s*\\.\\s*)?" + f + "\\s*[,)]")
                .matcher(controllerSource).find()) {
            return true;
        }
        // 形态三：this.<field> instanceof ShellQueryEditor editor { editor.bindCompletion(...) }
        // 编辑器声明成通用 Editor 类型时，先 instanceof 转成局部变量再绑定
        Matcher instanceOf = Pattern.compile("\\b" + f + "\\s+instanceof\\s+[A-Za-z0-9_.]+\\s+([A-Za-z0-9_$]+)")
                .matcher(controllerSource);
        while (instanceOf.find()) {
            String localVar = instanceOf.group(1);
            if (Pattern.compile("\\b" + Pattern.quote(localVar) + "\\s*\\.\\s*bindCompletion\\s*\\(")
                    .matcher(controllerSource).find()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 去掉块注释与行注释，避免注释里的示例代码干扰判断
     *
     * @param source 源码
     * @return 去掉注释后的源码
     */
    private static String stripComments(String source) {
        return source.replaceAll("(?s)<!--.*?-->", "")
                .replaceAll("(?s)/\\*.*?\\*/", "")
                .replaceAll("(?m)^\\s*//.*$", "");
    }
}
