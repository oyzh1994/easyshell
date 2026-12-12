package cn.oyzh.easyshell.db.data.file;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.fx.db.data.dto.DBDataImportConfig;
import cn.oyzh.fx.db.data.file.DBDataTypeFileReader;
import com.alibaba.fastjson2.JSONReader;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.Map;

/**
 * 保留高精度数值的 JSON 导入读取器。
 *
 * <p>公共读取器默认把 JSON 小数解析为 {@code double}，大整数或高精度 DECIMAL 会丢失有效位。
 * 这里显式启用 fastjson2 的 BigDecimal 解析特性，保证导入值与导出的 JSON 文本一致。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class ShellDataJsonTypeFileReader extends DBDataTypeFileReader {

    private JSONReader reader;

    private final DBDataImportConfig config;

    public ShellDataJsonTypeFileReader(File file, DBDataImportConfig config) throws Exception {
        super(file);
        this.config = config;
        JSONReader.Context context = new JSONReader.Context(
                JSONReader.Feature.UseBigDecimalForFloats,
                JSONReader.Feature.UseBigDecimalForDoubles);
        this.reader = JSONReader.of(
                FileUtil.getReader(file, Charset.forName(config.getCharset())), context);
        this.init();
    }

    @Override
    protected void init() throws Exception {
        if (this.reader.isEnd()) {
            return;
        }
        if (this.config.getRecordLabel() == null) {
            this.reader.startArray();
            return;
        }
        this.reader.nextIfObjectStart();
        String fieldName = this.reader.readFieldName();
        if (fieldName != null && fieldName.equalsIgnoreCase(this.config.getRecordLabel())) {
            this.reader.startArray();
        }
    }

    @Override
    public Map<String, Object> readRecord() throws Exception {
        if (this.reader == null || this.reader.isEnd()
                || this.reader.nextIfMatch(']')) {
            return null;
        }
        Map<String, Object> record = this.reader.readObject();
        this.reader.nextIfComma();
        return record;
    }

    @Override
    public void close() throws IOException {
        if (this.reader == null) {
            return;
        }
        if (this.config.getRecordLabel() != null) {
            this.reader.nextIfObjectEnd();
        }
        this.reader.close();
        this.reader = null;
    }
}
