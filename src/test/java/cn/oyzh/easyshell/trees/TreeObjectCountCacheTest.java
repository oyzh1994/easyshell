package cn.oyzh.easyshell.trees;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TreeObjectCountCacheTest {

    private static final Pattern ADD_METHOD = Pattern.compile(
            "public void add(Table|View|Function|Procedure|Event|Sequence)\\([^)]*\\)\\s*\\{(.*?)\\n\\s{4}\\}",
            Pattern.DOTALL);

    /**
     * 是否为懒加载数量模式：数量直接取自已加载的子节点，不再发起数量查询，因此无需失效缓存，也无需同步。
     *
     * @param source 源码
     * @return 结果
     */
    private static boolean isLazyCount(String source) {
        // 公共分组节点直接取已加载子节点数量；薄方言子类继承公共分组，数量同样取自子节点，不再单独维护缓存
        return source.contains("unfilteredChildrenSize()")
                || source.contains("getObjectSize()")
                || source.contains("extends ShellDBTableGroupTreeItem")
                || source.contains("extends ShellDBViewGroupTreeItem")
                || source.contains("extends ShellDBFunctionGroupTreeItem")
                || source.contains("extends ShellDBProcedureGroupTreeItem")
                || source.contains("extends ShellDBSequenceGroupTreeItem")
                || source.contains("extends ShellDBEventGroupTreeItem");
    }

    /**
     * 执行对象添加MethodsInvalidateCachedCounts处理
     *
     * @throws Exception 异常
     */
    @Test
    public void objectAddMethodsInvalidateCachedCounts() throws Exception {
        AtomicInteger methods = new AtomicInteger();
        try (Stream<Path> paths = Files.walk(Path.of("src/main/java/cn/oyzh/easyshell/trees"))) {
            // 对象新增入口集中在公共分组类，方言侧仅剩少数薄子类，两类都要覆盖
            paths.filter(path -> path.getFileName().toString().matches("Shell.*sTreeItem\\.java|ShellDB.*GroupTreeItem\\.java"))
                    .forEach(path -> {
                        try {
                            String source = Files.readString(path);
                            Matcher matcher = ADD_METHOD.matcher(source);
                            while (matcher.find()) {
                                methods.incrementAndGet();
                                String body = matcher.group(2);
                                // 懒加载模式下数量随子节点自动变化，无需显式失效缓存
                                if (!isLazyCount(source)) {
                                    assertTrue(path + " does not invalidate count after add",
                                            body.contains("clear" + matcher.group(1) + "Size();")
                                                    || body.contains("refreshCount();"));
                                }
                                assertFalse(path + " increments count manually",
                                        body.contains("incrementCount("));
                            }
                        } catch (Exception ex) {
                            throw new RuntimeException(path.toString(), ex);
                        }
                    });
        }
        assertTrue("Expected object add methods to be covered", methods.get() >= 10);
    }

    /**
     * 执行类型节点ExtraUsesUncached数量Getter处理
     *
     * @throws Exception 异常
     */
    @Test
    public void typeNodeExtraUsesUncachedCountGetter() throws Exception {
        AtomicInteger values = new AtomicInteger();
        AtomicInteger sharedGroups = new AtomicInteger();
        try (Stream<Path> paths = Files.walk(Path.of("src/main/java/cn/oyzh/easyshell/trees"))) {
            paths.filter(path -> path.getFileName().toString().matches("Shell.*sTreeItemValue\\.java"))
                    .forEach(path -> {
                        try {
                            String source = Files.readString(path);
                            if (!source.contains("public String extra()")) {
                                return;
                            }
                            values.incrementAndGet();
                            assertFalse(path + " reads cached count",
                                    source.contains("getCachedTableSize()")
                                            || source.contains("getCachedViewSize()")
                                            || source.contains("getCachedFunctionSize()")
                                            || source.contains("getCachedProcedureSize()")
                                            || source.contains("getCachedEventSize()")
                                            || source.contains("getCachedSequenceSize()"));
                        } catch (Exception ex) {
                            throw new RuntimeException(path.toString(), ex);
                        }
                    });
        }
        assertTrue("Expected legacy type node values to be covered", values.get() >= 5);
        try (Stream<Path> paths = Files.walk(Path.of("src/main/java/cn/oyzh/easyshell/trees"))) {
            // 对象新增入口集中在公共分组类，方言侧仅剩少数薄子类，两类都要覆盖
            paths.filter(path -> path.getFileName().toString().matches("Shell.*sTreeItem\\.java|ShellDB.*GroupTreeItem\\.java"))
                    .forEach(path -> {
                        try {
                            if (Files.readString(path).matches("(?s).*DB(Table|View|Function|Procedure|Event|Sequence)GroupTreeItem<.*")) {
                                sharedGroups.incrementAndGet();
                            }
                        } catch (Exception ex) {
                            throw new RuntimeException(path.toString(), ex);
                        }
                    });
        }
        // 各数据库对象分组节点统一继承公共分组节点，数量展示由公共节点值统一处理
        assertTrue("Expected shared group nodes to be covered", sharedGroups.get() >= 30);
    }

    /**
     * 统计GettersAreSynchronizedCachedGettersAreRemoved
     *
     * @throws Exception 异常
     */
    @Test
    public void countGettersAreSynchronizedAndCachedGettersAreRemoved() throws Exception {
        AtomicInteger getters = new AtomicInteger();
        Pattern getter = Pattern.compile(
                "public (?:synchronized )?(?:int|Integer) get(Table|View|Function|Procedure|Event|Sequence|Buckets|User|Collections)Size\\(\\)");
        Pattern sideEffectSetter = Pattern.compile(
                "public void set(?:Table|View|Function|Procedure|Event|Sequence|Buckets|User|Collection)Size\\(Integer ");
        try (Stream<Path> paths = Files.walk(Path.of("src/main/java/cn/oyzh/easyshell/trees"))) {
            // 对象新增入口集中在公共分组类，方言侧仅剩少数薄子类，两类都要覆盖
            paths.filter(path -> path.getFileName().toString().matches("Shell.*sTreeItem\\.java|ShellDB.*GroupTreeItem\\.java"))
                    .forEach(path -> {
                        try {
                            String source = Files.readString(path);
                            assertFalse(path + " still exposes a cached count getter",
                                    source.contains("getCachedTableSize()")
                                            || source.contains("getCachedViewSize()")
                                            || source.contains("getCachedFunctionSize()")
                                            || source.contains("getCachedProcedureSize()")
                                            || source.contains("getCachedEventSize()")
                                            || source.contains("getCachedSequenceSize()")
                                            || source.contains("getCachedBucketsSize()")
                                            || source.contains("getCachedUserSize()")
                                            || source.contains("getCachedCollectionsSize()"));
                            assertFalse(path + " still exposes a count setter",
                                    sideEffectSetter.matcher(source).find());
                            Matcher matcher = getter.matcher(source);
                            while (matcher.find()) {
                                getters.incrementAndGet();
                                // 懒加载模式的数量取值不再访问数据库，无需同步保护
                                if (!isLazyCount(source)) {
                                    assertTrue(path + " count getter is not synchronized",
                                            matcher.group().contains(" synchronized "));
                                }
                            }
                        } catch (Exception ex) {
                            throw new RuntimeException(path.toString(), ex);
                        }
                    });
        }
        assertTrue("Expected count getters to be covered", getters.get() >= 30);
    }
}
