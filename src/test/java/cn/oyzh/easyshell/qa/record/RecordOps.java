package cn.oyzh.easyshell.qa.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordFilter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import cn.oyzh.fx.db.record.DBRecordPrimaryKey;
import cn.oyzh.fx.db.record.DBRecordProperty;

/**
 * 记录页操作辅助：以方言无关的方式驱动 {@link ShellRecordTarget} 的增删改查、过滤与分页。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class RecordOps {

    private RecordOps() {
    }

    /**
     * 按列名查找字段。
     *
     * @param target target
     * @param name   列名
     * @return 字段
     */
    public static DBColumn column(ShellRecordTarget target, String name) {
        for (DBColumn c : target.columns()) {
            if (c.getName() != null && c.getName().equalsIgnoreCase(name)) {
                return c;
            }
        }
        throw new AssertionError("字段不存在: " + name);
    }

    /**
     * 构造一条新记录并设置若干列值。
     *
     * @param target target
     * @param values 列名->值
     * @return 记录
     */
    public static DBRecord record(ShellRecordTarget target, Object... values) {
        DBRecord record = target.newRecord();
        if (record == null) {
            throw new AssertionError("newRecord() 返回 null");
        }
        for (int i = 0; i < values.length; i += 2) {
            String col = (String) values[i];
            record.putValue(col, values[i + 1]);
        }
        return record;
    }

    /**
     * 插入一条记录。
     *
     * @param target target
     * @param record 记录
     * @return 生成主键值（自增时），否则 null
     */
    public static Object insert(ShellRecordTarget target, DBRecord record) {
        DBColumn pk = target.primaryKey();
        Object key = pk == null ? null : target.createKey(pk, record);
        target.insert(record.getRecordData(), key);
        // data() 会优先返回显式主键值，空值时回退到自增生成的 returnData。
        // 不能用 shouldReturnData() 判定：部分方言在生成键回写后会同步设置 data，
        // 此时该标志已经变为 false，但主键对象上仍有正确的生成值。
        if (key instanceof DBRecordPrimaryKey<?> primary) {
            return primary.data();
        }
        return null;
    }

    /**
     * 更新一条记录（走主键）。
     *
     * @param target target
     * @param record 记录（需含原主键值）
     * @param values 要改的列->值
     */
    public static void update(ShellRecordTarget target, DBRecord record, Object... values) {
        for (int i = 0; i < values.length; i += 2) {
            String col = (String) values[i];
            record.putValue(col, values[i + 1]);
            // UI 单元格编辑经 listener 调 setChanged(true)，测试需模拟该标记，
            // 否则 getChangedRecordData() 不会收集该列（生成空 update）。
            DBRecordProperty property = record.getProperty(col);
            if (property != null) {
                property.setChanged(true);
            }
        }
        DBColumn pk = target.primaryKey();
        Object key = pk == null ? null : target.createKey(pk, record);
        if (key != null) {
            target.update(record.getChangedRecordData(), key);
        } else {
            target.updateByOriginal(record.getChangedRecordData(), record.getOriginalRecordData());
        }
    }

    /**
     * 删除一条记录（走主键；无主键时按原始值）。
     *
     * @param target target
     * @param record 记录
     * @return 影响行数
     */
    public static long delete(ShellRecordTarget target, DBRecord record) {
        DBColumn pk = target.primaryKey();
        Object key = pk == null ? null : target.createKey(pk, record);
        return target.delete(record.getOriginalRecordData(), key);
    }

    /**
     * 分页查询。
     *
     * @param target  target
     * @param pageNo  页码
     * @param limit   每页条数
     * @param filters 过滤条件
     * @return 分页数据
     */
    public static Paging<DBRecord> page(ShellRecordTarget target, long pageNo, long limit,
                                        List<DBRecordFilter> filters) {
        return target.selectPage(pageNo, limit, filters);
    }

    /**
     * 按数值语义比较主键：Oracle NUMBER 回读为 BigDecimal，不能与 Integer 直接 equals。
     *
     * @param value    回读的主键值
     * @param expected 期望整数值
     * @return 数值相等返回 true
     */
    public static boolean sameId(Object value, long expected) {
        if (value == null) {
            return false;
        }
        try {
            return new BigDecimal(String.valueOf(value)).compareTo(BigDecimal.valueOf(expected)) == 0;
        } catch (NumberFormatException ex) {
            return false;
        }
    }

    /**
     * 收集分页记录的主键值列表（按返回顺序）。
     *
     * @param target target
     * @param page   分页数据
     * @return 主键值字符串列表
     */
    public static List<String> keys(ShellRecordTarget target, Paging<DBRecord> page) {
        List<String> result = new ArrayList<>();
        DBColumn pk = target.primaryKey();
        for (DBRecord record : page.dataList()) {
            if (pk == null) {
                result.add(String.valueOf(record.getValue("ID")));
            } else {
                result.add(String.valueOf(record.getValue(pk)));
            }
        }
        return result;
    }
}
