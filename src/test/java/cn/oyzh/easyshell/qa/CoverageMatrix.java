package cn.oyzh.easyshell.qa;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 数据库测试工具：覆盖矩阵。
 *
 * <p>收集「场景 × 方言」的执行结果，输出成一张一眼能看出覆盖情况的表。
 * 这是本工具相对分散测试类的核心增值：把散落在 markdown 里的矩阵变成可执行的、
 * 有通过/跳过/失败状态的报告，杜绝 {@code Assume} 静默跳过导致的假绿。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class CoverageMatrix {

    /**
     * 单个单元格状态
     */
    public enum Status {
        PASS("PASS"),
        FAIL("FAIL"),
        SKIP("SKIP");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        public String label() {
            return this.label;
        }
    }

    /**
     * 单个单元格结果
     */
    public static class Cell {
        private final String scenario;
        private final String driver;
        private final Status status;
        private final String detail;

        public Cell(String scenario, String driver, Status status, String detail) {
            this.scenario = scenario;
            this.driver = driver;
            this.status = status;
            this.detail = detail == null ? "" : detail;
        }

        public String scenario() {
            return this.scenario;
        }

        public String driver() {
            return this.driver;
        }

        public Status status() {
            return this.status;
        }

        public String detail() {
            return this.detail;
        }
    }

    private final List<Cell> cells = new ArrayList<>();

    /**
     * 记录一个结果。
     *
     * @param scenario 场景名
     * @param driver   方言标识
     * @param status   状态
     * @param detail   说明
     */
    public synchronized void record(String scenario, String driver, Status status, String detail) {
        this.cells.add(new Cell(scenario, driver, status, detail));
    }

    /**
     * 是否有失败单元格。
     *
     * @return 有失败返回 true
     */
    public boolean hasFailure() {
        return this.cells.stream().anyMatch(cell -> cell.status() == Status.FAIL);
    }

    /**
     * 失败单元格数量。
     *
     * @return 失败数
     */
    public synchronized int failureCount() {
        return (int) this.cells.stream().filter(cell -> cell.status() == Status.FAIL).count();
    }

    /**
     * 失败明细（用于断言消息）。
     *
     * @return 失败描述
     */
    public String failureSummary() {
        StringBuilder sb = new StringBuilder();
        for (Cell cell : this.cells) {
            if (cell.status() == Status.FAIL) {
                sb.append("\n  [FAIL] ").append(cell.scenario()).append(" / ")
                        .append(cell.driver()).append(" : ").append(cell.detail());
            }
        }
        return sb.toString();
    }

    /**
     * 当前记录的单元格总数（供场景断言判断执行期间是否已记录能力跳过）。
     *
     * @return 单元格总数
     */
    public int cellCount() {
        return this.cells.size();
    }

    /**
     * 读取指定下标的单元格状态。
     *
     * @param index 单元格下标
     * @return 单元格状态
     */
    public Status statusAt(int index) {
        return this.cells.get(index).status();
    }

    /**
     * 渲染为终端表格。
     *
     * @return 表格字符串
     */
    public String render() {
        return this.render("Database QA coverage matrix");
    }

    /**
     * 渲染为终端表格（自定义标题，供非数据库测试矩阵复用）。
     *
     * @param title 表格标题
     * @return 表格字符串
     */
    public String render(String title) {
        Map<String, Map<String, Cell>> byScenario = new LinkedHashMap<>();
        List<String> drivers = new ArrayList<>();
        for (Cell cell : this.cells) {
            Map<String, Cell> byDriver = byScenario.computeIfAbsent(
                    cell.scenario(), key -> new LinkedHashMap<>());
            Cell existing = byDriver.get(cell.driver());
            // 同一场景多步骤：FAIL 优先；否则 PASS 优先于 SKIP，避免末尾的
            // 能力 SKIP 覆盖整场 PASS 的观感（SKIP 仍计入 TOTAL 明细）。
            if (existing == null
                    || (existing.status() != Status.FAIL && cell.status() == Status.FAIL)
                    || (existing.status() == Status.SKIP && cell.status() == Status.PASS)) {
                byDriver.put(cell.driver(), cell);
            }
            if (!drivers.contains(cell.driver())) {
                drivers.add(cell.driver());
            }
        }
        int nameWidth = 34;
        int colWidth = 10;
        StringBuilder sb = new StringBuilder("\n");
        sb.append("========== ").append(title).append(" ==========\n");
        sb.append(String.format("%-" + nameWidth + "s", "scenario"));
        for (String driver : drivers) {
            sb.append(String.format("%-" + colWidth + "s", driver));
        }
        sb.append("\n");
        for (Map.Entry<String, Map<String, Cell>> entry : byScenario.entrySet()) {
            sb.append(String.format("%-" + nameWidth + "s", entry.getKey()));
            for (String driver : drivers) {
                Cell cell = entry.getValue().get(driver);
                String mark = cell == null ? "-" : cell.status().label();
                sb.append(String.format("%-" + colWidth + "s", mark));
            }
            sb.append("\n");
        }
        int pass = (int) this.cells.stream().filter(c -> c.status() == Status.PASS).count();
        int fail = (int) this.cells.stream().filter(c -> c.status() == Status.FAIL).count();
        int skip = (int) this.cells.stream().filter(c -> c.status() == Status.SKIP).count();
        sb.append(String.format("TOTAL: %d PASS, %d FAIL, %d SKIP%n", pass, fail, skip));
        sb.append("=================================================\n");
        return sb.toString();
    }
}
