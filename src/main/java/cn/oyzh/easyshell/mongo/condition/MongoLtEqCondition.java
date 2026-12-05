package cn.oyzh.easyshell.mongo.condition;

import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.i18n.I18nHelper;
import com.mongodb.client.model.Filters;
import org.bson.Document;
import org.bson.conversions.Bson;

import java.util.Arrays;

/**
 * 小于等于条件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoLtEqCondition extends MongoCondition {

    public final static MongoLtEqCondition INSTANCE = new MongoLtEqCondition();

    /**
     * 构造MongoLtEqCondition实例
     */
    public MongoLtEqCondition() {
        super(I18nHelper.ltEq(), "<=");
    }

    @Override
    public Bson wrapCondition(String columnName, Object condition) {
        Bson bson1;
        if (ShellMongoUtil.ID.equals(columnName)) {
            bson1 = Filters.expr(
                    new Document("$lte", Arrays.asList(
                            new Document("$toString", "$_id"),
                            condition
                    ))
            );
        } else {
            bson1 = Filters.and(Filters.exists(columnName), Filters.lte(columnName, condition));
        }
        return bson1;
    }
}
