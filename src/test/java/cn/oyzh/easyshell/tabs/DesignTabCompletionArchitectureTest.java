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
     * 所有使用查询编辑器的设计页都必须绑定补全上下文
     *
     * @throws Exception 异常
     */
    @Test
    public void designPagesBindCompletion() throws Exception {
        assertTrue("设计页 FXML 目录不存在: " + ROOT.toAbsolutePath(), Files.isDirectory(ROOT));
        List<String> violations = new ArrayList<>();
        List<String> controllers = new ArrayList<>();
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
                String source = stripComments(Files.readString(controller));
                if (!source.contains("bindCompletion(") && !source.contains("bindViewCompletion(")) {
                    violations.add(controller.toString());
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
        assertTrue("守卫未扫描到任何设计页，可能已失效: " + controllers, controllers.size() >= 7);
        assertTrue("设计页的 SQL 编辑器未绑定补全上下文（补全将只有关键字）:\n"
                + String.join("\n", violations), violations.isEmpty());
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
