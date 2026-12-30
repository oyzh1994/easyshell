package cn.oyzh.easyshell.sync.importer;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;

import java.util.List;

/**
 * 外部连接导入解析结果
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellExternalImportResult {

    private final List<ShellConnect> connects;

    private final List<ShellGroup> groups;

    private final int skippedCount;

    public ShellExternalImportResult(List<ShellConnect> connects, List<ShellGroup> groups, int skippedCount) {
        this.connects = connects;
        this.groups = groups;
        this.skippedCount = skippedCount;
    }

    public List<ShellConnect> getConnects() {
        return this.connects;
    }

    public List<ShellGroup> getGroups() {
        return this.groups;
    }

    public int getSkippedCount() {
        return this.skippedCount;
    }
}
