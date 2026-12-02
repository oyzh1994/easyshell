package cn.oyzh.easyshell.data.db.dto;

import cn.oyzh.easyshell.db.data.dto.ShellDataExportTable;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 数据库数据导出表
 * <p>
 * 由各数据库专用导出对象（ShellDamengDataExportTable 等）合并而来，
 * 在通用导出对象基础上提供记录列表的类型化访问。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBDataExportTable extends ShellDataExportTable {

    /**
     * 获取记录列表，查询导出用
     *
     * @return 记录列表
     */
    @SuppressWarnings("unchecked")
    public List<? extends DBRecord> getRecordList() {
        Object records = this.getRecords();
        return records == null ? null : (List<? extends DBRecord>) records;
    }
}
