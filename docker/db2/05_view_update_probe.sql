-- ---------------------------------------------------------------------------
-- EasyShell DB2 简单联表视图更新探测
-- 预期 11.5 READONLY=Y 的视图返回只读错误；末尾回滚避免修改测试数据。
-- ---------------------------------------------------------------------------

CONNECT TO TESTDB;

UPDATE DEMO.V_EMP_DEPT
SET SALARY = SALARY
WHERE EMP_ID = 1;

ROLLBACK;

TERMINATE;
