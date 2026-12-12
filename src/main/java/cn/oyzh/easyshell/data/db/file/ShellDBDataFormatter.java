package cn.oyzh.easyshell.data.db.file;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBUtil;
import com.alibaba.fastjson2.JSON;

import java.util.List;
import java.util.Map;

/**
 * 数据库数据文件格式化器
 * <p>
 * 由各数据库专用写入器（ShellDamengTypeFileWriter 等）的方言值格式化逻辑合并而来，
 * 通用文件写入器经由此处回调各数据库的差异逻辑。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public abstract class ShellDBDataFormatter {

    /**
     * 数据库方言
     *
     * @return 方言
     */
    public abstract DBDialect getDialect();

    /**
     * 参数化（值模式，用于 Csv/Txt/Excel/Json/Xml/Html 等文本值输出）
     *
     * @param column 字段
     * @param value  值
     * @param config 导出配置
     * @return 参数化后的值
     */
    public abstract Object parameterized(DBColumn column, Object value, DBDataExportConfig config);

    /**
     * 参数化（SQL模式，用于 Sql 文件的 SQL 字面量输出）
     *
     * @param column 字段
     * @param value  值
     * @param config 导出配置
     * @return SQL 字面量
     */
    public abstract Object parameterizedSql(DBColumn column, Object value, DBDataExportConfig config);

    /**
     * 构建单条记录的 INSERT 语句，返回 null 时由 {@link ShellDBSqlTypeFileWriter} 使用通用模板构建
     *
     * @param columns      字段列表
     * @param object       记录
     * @param includeTitle 是否包含字段名
     * @return INSERT 语句，null 表示使用通用模板
     */
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        return null;
    }

    /**
     * 获取 INSERT 目标表引用，如 "schema"."table"
     *
     * @param columns 字段列表
     * @return 表引用
     */
    public String tableReference(DBColumns<? extends DBColumn> columns) {
        return DBUtil.wrap(columns.tableName(), this.getDialect());
    }

    /**
     * 获取写入头前的额外语句，如自增主键插入开关
     *
     * @param columns 字段列表
     * @param table   表名称
     * @return 额外语句列表
     */
    public List<String> headerLines(DBColumns<? extends DBColumn> columns, String table) {
        return List.of();
    }

    /**
     * 获取写入尾的额外语句，如序列值重置
     *
     * @param columns 字段列表
     * @param table   表名称
     * @return 额外语句列表
     */
    public List<String> tailLines(DBColumns<? extends DBColumn> columns, String table) {
        return List.of();
    }

    /**
     * 限制符转义值，如 db2 对特殊字符的转义
     *
     * @param value 值
     * @return 转义后的值
     */
    public Object delimitValue(Object value) {
        return value;
    }

    /**
     * JSON 值序列化
     *
     * @param column 字段
     * @param value  值
     * @param config 导出配置
     * @return 序列化后的文本
     */
    public String jsonValue(DBColumn column, Object value, DBDataExportConfig config) {
        return JSON.toJSONString(value);
    }

    /**
     * JSON 导出前的原始值处理
     * <p>
     * JSON 文件的值最终由 {@link #jsonValue} 序列化，序列化过程自带转义；
     * 若此处按文本/SQL 语境先行转义（例如把 {@code "} 转成 {@code \"}），
     * 序列化会再转义一次反斜杠，导入端拿到的值就与导出前不一致。
     * 因此方言需要转义文本时必须覆写本方法，把「文本格式转义」与
     * 「JSON 序列化」区分开。
     *
     * @param column 字段
     * @param value  值
     * @param config 导出配置
     * @return 处理后的值
     */
    public Object jsonRawValue(DBColumn column, Object value, DBDataExportConfig config) {
        // parameterized 面向 CSV/TXT/XML 等文本格式，会把 " / \n / \t 转成可见转义序列，
        // 且不再转义原始反斜杠；对 JSON 来说这既会双重转义，也无法可靠反解
        // （原始 \f 与换页符格式化后都是 \f）。JSON 字符串交回原始值，由 JSON 序列化器转义；
        // 日期、布尔、二进制等非文本值仍走 parameterized 做方言格式归一化。
        if (value instanceof CharSequence text) {
            return text.toString();
        }
        return this.parameterized(column, value, config);
    }

    /**
     * XML 值处理，默认与值模式一致
     *
     * @param column 字段
     * @param value  值
     * @param config 导出配置
     * @return 处理后的值
     */
    public Object xmlValue(DBColumn column, Object value, DBDataExportConfig config) {
        // 与 JSON 同理：XML 写入器会按 XML 规则转义 & < > " '，
        // 不能再按 CSV/TXT 口径把文本转成 \" / \n 等可见转义，否则导入端只能拿到字面量。
        if (value instanceof CharSequence text) {
            return text.toString();
        }
        return this.parameterized(column, value, config);
    }

    /**
     * 转义 XML 文本节点和属性值
     *
     * @param value 原始值
     * @return 转义后的值
     */
    public String escapeXml(Object value) {
        if (value == null) {
            return "";
        }
        return value.toString()
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
