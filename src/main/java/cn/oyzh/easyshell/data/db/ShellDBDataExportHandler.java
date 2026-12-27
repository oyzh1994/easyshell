package cn.oyzh.easyshell.data.db;

import cn.oyzh.easyshell.data.db.file.ShellDBCsvTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.data.db.file.ShellDBExcelTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBHtmlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBJsonTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBSqlTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTxtTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBTypeFileWriter;
import cn.oyzh.easyshell.data.db.file.ShellDBXmlTypeFileWriter;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.handler.DBDataExportHandler;

import java.io.IOException;

/**
 * ShellDBDataExportHandler 类。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public abstract class ShellDBDataExportHandler extends DBDataExportHandler {

    /**
     * 构造数据处理器
     *
     * @param dialect 数据库方言
     */
    public ShellDBDataExportHandler(DBDialect dialect) {
        super(dialect);
    }

    /**
     * 初始化写入器
     *
     * @param filePath  文件路径
     * @param columns   字段列表
     * @param formatter 数据格式化器
     * @return 类型文件写入器
     * @throws IOException IO异常
     */
    protected ShellDBTypeFileWriter initWriter(String filePath, DBColumns<?> columns, ShellDBDataFormatter formatter) throws IOException {
        if (this.isSqlType()) {
            return new ShellDBSqlTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isExcelType()) {
            return new ShellDBExcelTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isHtmlType()) {
            return new ShellDBHtmlTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isJsonType()) {
            return new ShellDBJsonTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isXmlType()) {
            return new ShellDBXmlTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isCsvType()) {
            return new ShellDBCsvTypeFileWriter(filePath, this.config, columns, formatter);
        }
        if (this.isTxtType()) {
            return new ShellDBTxtTypeFileWriter(filePath, this.config, columns, formatter);
        }
        return null;
    }
}
