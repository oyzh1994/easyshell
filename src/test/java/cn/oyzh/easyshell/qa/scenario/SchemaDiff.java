package cn.oyzh.easyshell.qa.scenario;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 结构差异：把两份 {@link SchemaSnapshot} 归一化为 added / removed / changed 三类。
 *
 * <p>快照相等只能回答「有没有差异」，精确差异才能回答「差异是不是我们想要的」。
 * 行以第一个 {@code |} 前的部分作为对象键，因此同一列的长度/注释变化会记为
 * changed，而不会混成一次新增 + 一次删除。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class SchemaDiff {

    /**
     * 差异结果。
     */
    public record Diff(List<String> added, List<String> removed, List<String> changed) {
    }

    private SchemaDiff() {
    }

    /**
     * 计算从 before 到 after 的差异。
     */
    public static Diff between(String before, String after) {
        Map<String, String> beforeLines = index(lines(before));
        Map<String, String> afterLines = index(lines(after));
        List<String> added = new ArrayList<>();
        List<String> removed = new ArrayList<>();
        List<String> changed = new ArrayList<>();
        for (Map.Entry<String, String> entry : beforeLines.entrySet()) {
            String target = afterLines.get(entry.getKey());
            if (target == null) {
                removed.add(entry.getValue());
            } else if (!target.equals(entry.getValue())) {
                changed.add(entry.getKey() + ": " + entry.getValue() + " -> " + target);
            }
        }
        Set<String> beforeKeys = new LinkedHashSet<>(beforeLines.keySet());
        for (Map.Entry<String, String> entry : afterLines.entrySet()) {
            if (!beforeKeys.contains(entry.getKey())) {
                added.add(entry.getValue());
            }
        }
        return new Diff(List.copyOf(added), List.copyOf(removed), List.copyOf(changed));
    }

    private static List<String> lines(String snapshot) {
        if (snapshot == null || snapshot.isBlank()) {
            return List.of();
        }
        return List.of(snapshot.split("\\R"));
    }

    private static Map<String, String> index(List<String> lines) {
        Map<String, String> result = new LinkedHashMap<>();
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            int separator = line.indexOf('|');
            String key = separator < 0 ? line : line.substring(0, separator);
            result.put(key, line);
        }
        return result;
    }
}
