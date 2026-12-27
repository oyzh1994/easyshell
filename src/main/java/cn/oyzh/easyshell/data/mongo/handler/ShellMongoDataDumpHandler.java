package cn.oyzh.easyshell.data.mongo.handler;

import cn.oyzh.easyshell.mongo.record.MongoRecordPrimaryKey;
import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.dto.Project;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.collection.MongoCollection;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.mongo.function.MongoFunction;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.util.mongo.ShellMongoDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataDumpHandler;

import java.io.IOException;
import java.util.List;

/**
 * Mongo数据转储处理器
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoDataDumpHandler extends DBDataDumpHandler {

    /**
     * mongodb客户端
     */
    protected ShellMongoClient dbClient;

    /**
     * 构造 Mongo数据转储处理器
     *
     * @param dbClient 数据库客户端
     * @param dbName   数据库名称
     */
    public ShellMongoDataDumpHandler(ShellMongoClient dbClient, String dbName) {
        super(DBDialect.MONGODB);
        this.dbName = dbName;
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        if (this.fileWriter == null || this.dumpType == null || this.dataType == null) {
            throw new RuntimeException("parameter invalid!");
        }
        this.message("Dump Starting");
        try {
            this.writeHeader();
            if (this.dumpType == 1) {
                try {
                    this.dumpCollection();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
                try {
                    this.dumpFunction();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            } else if (this.dumpType == 2) {
                try {
                    MongoCollection collection = new MongoCollection();
                    collection.setDbName(this.dbName);
                    collection.setName(this.tableName);
                    this.dumpCollection(collection);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        } catch (Exception ex) {
            this.handleDumpError(ex);
        } finally {
            try {
                this.writeTail();
            } catch (Exception ex) {
                this.handleDumpError(ex);
            } finally {
                try {
                    this.fileWriter.close();
                } finally {
                    this.message("Dump Finished");
                    this.message("Dump File To -> " + this.dumpFile.getPath());
                }
            }
        }
    }

    /**
     * 转储所有集合
     *
     * @throws Exception 异常
     */
    protected void dumpCollection() throws Exception {
        List<MongoCollection> collections = this.dbClient.listCollections(this.dbName);
        if (CollectionUtil.isNotEmpty(collections)) {
            for (MongoCollection table : collections) {
                try {
                    this.checkInterrupt();
                    this.dumpCollection(table);
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    /**
     * 转储指定集合
     *
     * @param collection 集合
     * @throws Exception 异常
     */
    protected void dumpCollection(MongoCollection collection) throws Exception {
        String line0 = "";
        String line1 = "// ----------------------------";
        String line2 = "// Collection structure for " + collection.getName();
        String line3 = "// ----------------------------";
        String line4 = "db.getCollection('" + collection.getName() + "').drop();";
        String line5 = "db.createCollection('" + collection.getName() + "');";
        this.message("Dumping Collection " + collection.getName());
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3, line4, line5));
        if (this.isDumpRecord()) {
            this.message("Dumping Records of Collection " + collection.getName());
            this.dumpRecord(collection.getName());
        }
    }

    /**
     * 转储集合记录
     *
     * @param tableName 集合名称
     * @throws Exception 异常
     */
    protected void dumpRecord(String tableName) throws Exception {
        long start = 0;
        String line0 = "";
        String line1 = "// ----------------------------";
        String line2 = "// Documents of " + tableName;
        String line3 = "// ----------------------------";
        this.fileWriter.appendLines(List.of(line0, line1, line2, line3));
        while (true) {
            long nextStart = start + this.queryLimit;
            try {
                this.checkInterrupt();
                long start1 = System.currentTimeMillis();
                DBRecordSelectParam<MongoColumn, MongoRecordPrimaryKey> param = new DBRecordSelectParam<>(this.dbName, null);
                param.setStart(start);
                param.setReadonly(true);
                param.setDbName(this.dbName);
                param.setCollectionName(tableName);
                param.setLimit((long) this.queryLimit);
                List<MongoRecord> records = this.dbClient.selectCollectionRecords(param);
                if (CollectionUtil.isEmpty(records)) {
                    break;
                }
                long end1 = System.currentTimeMillis();
                JulLog.info("Query elapsed: {} ms", (end1 - start1));
                long start2 = System.currentTimeMillis();
                List<String> inserts = ShellMongoDataUtil.toInsertScript(records);
                this.fileWriter.appendLines(inserts);
                long end2 = System.currentTimeMillis();
                JulLog.info("Write elapsed: {} ms", (end2 - start2));
                this.processed(records.size());
            } catch (Exception ex) {
                this.handleDumpError(ex);
            } finally {
                start = nextStart;
            }
        }
    }

    /**
     * 转储函数
     *
     * @throws Exception 异常
     */
    protected void dumpFunction() throws Exception {
        List<MongoFunction> functions = this.dbClient.listFunctions(this.dbName);
        if (CollectionUtil.isNotEmpty(functions)) {
            for (MongoFunction function : functions) {
                try {
                    this.checkInterrupt();
                    this.message("Dumping Function " + function.getName());
                    String line0 = "";
                    String line1 = "// ----------------------------";
                    String line2 = "// Function structure for " + function.getName();
                    String line3 = "// ----------------------------";

                    String id = ShellMongoDataUtil.buildRecordValue(function.getName(), 0).toString();
                    String dropFunction = """
                            db.getCollection('system.js').deleteOne({
                                _id: $id
                            });
                            """;
                    dropFunction = dropFunction.replace("$id", id);

                    String createDefinition = """
                            db.getCollection('system.js').insert({
                                _id: $id,
                                value: $code
                            });
                            """;
                    String code = ShellMongoDataUtil.toCodeScript(function.getCode());
                    createDefinition = createDefinition.replace("$id", id).replace("$code", code);
                    this.fileWriter.appendLines(List.of(line0, line1, line2, line3, dropFunction, createDefinition));
                    this.processedIncr();
                } catch (Exception ex) {
                    this.handleDumpError(ex);
                }
            }
        }
    }

    @Override
    protected void writeHeader() throws IOException {
        String version = this.dbClient.selectVersion();
        String clientCharacter = "utf-8";
        String header = "/*\n";
        header += " " + Project.load().getName() + " Data Transfer";
        header += "\n\n";
        header += " Source Server : " + this.dbClient.getShellConnect().getName();
        header += "\n";
        header += " Source Server Type : Mongdb";
        header += "\n";
        header += " Source Server Version : " + version;
        header += "\n";
        header += " Source Host : " + this.dbClient.getShellConnect().getHost();
        header += "\n";
        header += " Source Database : " + this.dbName;
        header += "\n\n";
        header += " Target Server Type : Mongodb";
        header += "\n";
        header += " Target Server Version : " + version;
        header += "\n";
        header += " File Encoding : " + clientCharacter;
        header += "\n\n";
        header += " Date : " + DateHelper.formatDateTimeSimple();
        header += "\n";
        header += "*/";

        this.fileWriter.writeLines(List.of(header));
    }

    @Override
    protected void writeTail() throws IOException {

    }

    /**
     * 获取数据库客户端
     *
     * @return 数据库客户端
     */
    public ShellMongoClient getDbClient() {
        return dbClient;
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellMongoClient dbClient) {
        this.dbClient = dbClient;
    }
}
