# legacy 旧版归档目录

本目录集中存放 easyshell 的旧版/过时文件，不参与编译、打包与资源加载。

- `src/main/java/...`：原 `src/main/java/...` 下的全文注释 Java 类及已停用旧包（如 `ssh1`/`ssh2`/`sftp1`/`sftp2`/`vnc1`），停用 Java 文件直接按原包路径并入此处，不再单设停用目录。
- `src/main/resources/...`：原 `src/main/resources/...` 下全文注释的 FXML/CSS 等过时资源，保留原相对路径结构。
- `src/test/java/...`：原测试目录下的全文注释测试及停用测试。
- `i18n/`、`image/`、`md/`、`screenshot/`：历史归档材料。

约定：过时文件一律按原组织结构移入本目录对应路径，不再留在 `src/` 中（详见根目录 `AGENTS.md` 第 7 条及硬性规则）。
