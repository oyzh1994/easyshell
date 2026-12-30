package cn.oyzh.easyshell.sync.importer;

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
    NAVICAT("Navicat (.ncx)", "ncx");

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
     * 判断文件扩展名是否属于当前导入来源
     *
     * @param file 文件
     * @return 是否匹配
     */
    public boolean accept(File file) {
        if (file == null) {
            return false;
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
