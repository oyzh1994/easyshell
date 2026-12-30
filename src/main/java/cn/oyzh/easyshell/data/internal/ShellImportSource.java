package cn.oyzh.easyshell.data.internal;

import cn.oyzh.common.file.FileNameUtil;
import cn.oyzh.common.util.StringUtil;

import java.io.File;

/**
 * 连接配置导入来源
 *
 * @author oyzh
 * @since 2026-12-30
 */
public enum ShellImportSource {

    /**
     * EasyShell 自有导出格式
     */
    EASYSHELL("EasyShell", "json"),

    /**
     * DBX 导出格式（.json / .dbx，支持加密信封）
     */
    DBX("DBX", "dbx", "json"),

    /**
     * Navicat NCX 导出格式
     */
    NAVICAT("Navicat (.ncx)", "ncx"),

    /**
     * FinalShell 连接配置（导出 JSON 或数据目录）
     */
    FINALSHELL("FinalShell", "json"),

    /**
     * MobaXterm 会话配置文件
     */
    MOBAXTERM("MobaXterm", "ini", "mxtsessions", "moba"),

    /**
     * DBeaver 数据源配置（data-sources.json / 旧版 .dbeaver-data-sources.xml）
     */
    DBEAVER("DBeaver", "json", "xml"),

    /**
     * DataGrip / JetBrains dataSources.xml 或 DataSourceSettings 片段
     */
    DATAGRIP("DataGrip", "xml");

    private final String label;

    private final String[] extensions;

    ShellImportSource(String label, String... extensions) {
        this.label = label;
        this.extensions = extensions;
    }

    public String getLabel() {
        return this.label;
    }

    public String[] getExtensions() {
        return this.extensions.clone();
    }

    /**
     * 是否支持选择目录导入
     *
     * @return 结果
     */
    public boolean supportsFolder() {
        return this == FINALSHELL;
    }

    /**
     * 判断文件（或目录）是否属于当前导入来源
     *
     * @param file 文件
     * @return 是否匹配
     */
    public boolean accept(File file) {
        if (file == null) {
            return false;
        }
        if (file.isDirectory()) {
            return this.supportsFolder();
        }
        String ext = FileNameUtil.extName(file.getName());
        if (StringUtil.isBlank(ext)) {
            return false;
        }
        for (String allowed : this.extensions) {
            if (allowed.equalsIgnoreCase(ext)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return this.label;
    }
}
