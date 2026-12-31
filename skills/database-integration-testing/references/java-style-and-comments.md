# Java 注释 / 引用 / 格式规范与解决方案

本文件是 EasyShell 源码的**强制代码风格契约**，适用于 `src/main/java`、`src/test/java`
下所有 `.java` 文件。评审任何改动、提交前自查、补注释或做重构时都按此执行。

配套工具：`scripts/java_style_audit.py`（扫描 + 机械修复），`scripts/java_member_sorter.py`
（大文件成员排序 + 方法补 Javadoc）。任何规则变更必须同步更新本文件与脚本。

---

## 1. 注释规范

### 1.1 类与方法都应尽量注释

- 类 / 接口 / 枚举 / record 声明必须有 Javadoc，说明职责，且带 `@author` 与 `@since`。
- 方法尽量有 Javadoc：业务方法、公共 API、方言重写入口、工具方法必须注释。
- 「尽量」的合理边界（避免制造无信息量的噪音注释）：
  - 纯粹的 getter / setter / 简单委托（一行 `return this.xxx`）、
    Lombok 式数据对象的访问器可不写 Javadoc；
  - 手写的状态标志位 `isXxx()` / 简单布尔返回，若名字已完全自解释可不写；
  - 但 public/protected 的方法、接口契约方法、任何含分支逻辑的方法必须注释。
- 补注释用 `python3 scripts/java_member_sorter.py doc <file.java>`（只补缺失的，不动已有）。
  生成后**人工复核** `@param` / `@return` 是否与真实签名对齐（见 1.3），机械生成仅作起点。

### 1.2 重写方法不写注释

- 带 `@Override` 的方法不写 Javadoc；语义由父接口 / 父类契约承载，重复注释会与父契约失同步。
- 唯一例外：重写方法需要补充**本方言特有约束**（如某驱动不支持某能力而抛异常），
  此时用**行内 `//` 注释**说明，而不要用 Javadoc 重复签名描述。
- 检测：`java_style_audit.py scan --check override-doc`，报告 `@Override` 上方残留的 Javadoc。

### 1.3 注释参数 / 说明与真实签名对齐

- `@param` 的名字、个数必须与真实形参**逐一一致**；泛型形参加 `@param <T>`。
- `@return` 必须与真实返回类型语义一致：`void` 不写 `@return`；
  `boolean` 写「是否…」；返回对象写清不存在时是否为 `null`。
- `@throws` 只在方法确实主动抛出该受检异常时声明。
- 重命名参数、改返回类型、增删参数时，**同步修改 Javadoc**——这是最常见的失配来源。
- 检测：`scan --check param`，比较 Javadoc 的 `@param` 集合与签名真实参数集合。
- 修正：`scripts/java_member_sorter.py doc` 会按真实签名生成 `@param`，可用来重建失配注释。

### 1.4 @since 对齐首次 git 提交日期

- 格式固定 `yyyy-MM-dd`，禁止 `2026年9月2日`、`v1.2`、空值等其他形式。
- 日期取该文件**首次进入版本库的提交日期**：

  ```bash
  git log --diff-filter=A --follow --date=short --format=%ad -- <file> | tail -1
  ```

- 注意：同一文件后续重构（如本 skill 把事件设计页统一到 db）**不更新 `@since`**，
  仍保留首次提交日期；新文件才用当天首次提交日期。
- 检测 / 修复：`scan --check since` / `fix`（脚本用 `git log` 批量建立路径→首次日期映射）。

### 1.5 @author 默认 oyzh

- 无特别声明时一律 `@author oyzh`。
- 只有文件顶部注释明确标注其他作者（如第三方来源、明确署名的贡献代码）才保留原作者，
  并在评审记录里说明依据。
- 全文注释停用的历史文件（整段 `//` 注释、含 `@author {author}` 模板占位）不参与判定。
- 检测 / 修复：`scan --check author` / `fix`。

---

## 2. 引用规范

### 2.1 尽量不用全限定名（同名类除外）

- 代码中用 `import` + 短类名，不写 `cn.oyzh.easyshell.xxx.Yyy` 全限定名。
- 合法例外（保留全限定名，不必改）：
  - **同名类冲突**：如两个包下都有 `ValkeySVGGlyph`、`Date`（`java.sql` vs `java.util`），
    同文件需同时使用时用全限定名区分；
  - 注解参数 / 泛型边界里为避免 import 污染而就地限定（仍需评估是否可 import）。
- 典型应修场景：声明里写 `implements cn.oyzh.easyshell.db.event.ShellEventTarget<C>`，
  应改为 import + `implements ShellEventTarget<C>`。
- 检测：`scan --check fqref`，输出文件、行号与命中文本（排除 package/import 行）。
- 修复：确认非同名冲突后，把全限定名加入 import 并替换为短类名；编译验证。

---

## 3. 格式规范

### 3.1 方法和类成员之间必须保留且只保留单个空行

- 方法之间以及类成员之间（字段、构造方法、方法、初始化块、嵌套类型等）必须保留且只保留单个空行，不多也不少：
  不得连续出现两个及以上空行，也不得省略空行。
- 该规则只针对源码中的真实空行；字符串 / 文本块 / 注释内的空白不受约束
  （检测器先用代码视图屏蔽注释与字符串，避免误报文本块 SQL）。
- 检测 / 修复：`scan --check blank` / `fix --check blank --apply`（连续空行压成单个，成员间缺失空行补一个）。

### 3.2 反射：尽量不用，必要则加 TODO 说明

- 优先用直接调用、接口契约、泛型、函数式回调替代反射。
- **放宽项**：`Class.forName` 默认不计入反射告警。自定义类加载器、JDBC 驱动注册、
  按配置加载实现类都依赖它；使用时仍应优先传 `initialize=false` 与显式 `ClassLoader`，
  避免意外触发静态初始化。
- **封装项**：经 `ReflectUtil` / `ShellDriverReflectionUtil` 调用的反射点，必要性在封装类统一说明，
  调用处不再逐个要求 TODO；但直接写 `java.lang.reflect.*`
  （`getDeclaredMethod/getDeclaredField/setAccessible/getMethods/getField` 等）仍按裸反射处理。
- 确有必要使用裸反射（典型合法场景：QA harness 调私有方法、第三方私有字段/方法兼容、
  运行期扫描得到的实现类、方言专用强类型 init 方法），
  必须在反射点加**明确 TODO 说明**：

  ```java
  // TODO(reflect): 需要在运行时按方言动态调用 loadXxxInfo，方法名由构造参数决定，
  //     无法静态分派；保留反射并在此说明必要性，勿在重构中移除本注释。
  Method m = target.getClass().getDeclaredMethod(name);
  ```

- 说明要点：为什么不能用直接调用 / 接口替代、反射的目标是什么、维护者需要注意什么。
- 检测：`scan --check reflect`，列出无 TODO 说明的裸反射点；不再把
  `DocumentBuilderFactory.newInstance()`、`ToolMethod.invoke()` 等误判为反射。
- 去除反射时，同步删除对应 TODO；新增裸反射必须同时新增 TODO。

---

## 4. 解决方案：审计与修复工作流

### 4.1 一次全量体检

```bash
python3 skills/database-integration-testing/scripts/java_style_audit.py scan \
  --out /tmp/style_audit.json
```

输出各类不合规的「处数 / 涉及文件数」，JSON 含文件、行号、命中文本，便于分派。

### 4.2 定向检查

```bash
python3 skills/database-integration-testing/scripts/java_style_audit.py scan \
  --scope src/main/java/cn/oyzh/easyshell/db --check author,since,param,fqref
```

### 4.3 机械修复（可安全自动化的部分）

```bash
# 先 dry-run 看将改动哪些文件
python3 skills/database-integration-testing/scripts/java_style_audit.py fix \
  --check blank,author,since
# 确认无误后写入
python3 skills/database-integration-testing/scripts/java_style_audit.py fix \
  --check blank,author,since --apply
```

- `fix` 只做**无歧义**的机械修复：连续空行压平、类成员间缺失空行补齐、`@author` 统一 oyzh、`@since` 对齐首次提交日期。
- `fqref`（同名类需人工判断）与 `reflect`（必要性需人工判断）**不自动改**，只出报告。
- `class-doc` / `method-doc`（补注释）用 `java_member_sorter.py doc` 辅助，且必须人工复核语义。

### 4.4 修复后验证

- 源码改动后串行 `mvn -o -DskipTests compile`（IDEA JPS 与 Maven 争用 `target/classes` 会造成误判）。
- 涉及某方言 / 模块的行为改动，跑该方言定向契约测试；禁止全量 `mvn test`。
- 补注释、改格式等纯文本改动，至少确认编译通过且 `git diff --stat` 范围符合预期。

---

## 5. 判定优先级与例外总则

1. **确定性高的机械项**（author / since / blank / 非同名 fqref）→ 直接修，改后编译。
2. **需语义判断项**（reflect TODO、param 对齐、class/method 注释）→ 逐个判断，不批量脑补。
3. **全文注释停用的文件** → 整段 `//` 的历史代码不参与注释 / 引用判定，保持原样（项目不删旧代码规则）。
4. **既有约定优先**：若仓库已有稳定约定（如 `@since` 已对齐 git、某类反射是框架必需），
   不因脚本报告而「修正」为错误值；脚本报告需人工复核后再动。
5. **改动范围克制**：大型历史代码库的存量问题按「新增 / 修改的代码必须合规，
   存量问题按Touch时修正」推进，避免一次性生成数万行无信息量注释淹没真正变更。
