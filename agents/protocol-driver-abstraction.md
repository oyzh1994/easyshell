# 协议驱动抽象与版本一致性

> 创建日期：2026-12-07
> 范围：把 JDBC 驱动体系（坐标、镜像、依赖解析、隔离加载、版本目录、租约）抽到 `base-common`，
> 并为 MongoDB、Redis/Valkey、串口、SMB、对象存储族（S3/MinIO/COS/OSS/OBS）、HTTP、WebDAV、
> Telnet/RSH/RLogin/FTP 建立协议驱动清单与版本一致性校验。
> 状态：框架、清单、版本校验、驱动页标记、启动汇总提示、连接前拦截、驱动包安装/升级已完成；
> 类库已从发行包移出（打包排除，pom 保持 `compile` 作用域让开发态类路径自足），运行期由启动器的
> `LauncherClassLoader` 把驱动目录 jar 接进应用类路径（见 §6）。

## 1. 为什么分两类驱动

| 维度 | JDBC 驱动 | 其他协议类库 |
| --- | --- | --- |
| 版本选择 | 用户可选仓库中任意版本，多版本并存 | 必须与接入代码编译时的版本一致 |
| 入口发现 | `META-INF/services/java.sql.Driver` + `acceptsURL` | 固定类名，由协议适配器硬编码引用 |
| 升级风险 | 低（同版本线基本兼容） | 高（API 在补丁版本间也可能变） |
| 清单形态 | `drivers` 段：一个数据库类型一个版本线 | `protocols` 段：一个协议一条声明 |
| 版本字段 | `latestVersion`（版本线的最新版） | `version`（唯一允许的绑定版本） |
| 字段约定 | 两者都用 `protocols` 列表（JDBC 为 `["jdbc"]`）、都用 `driverClass` 声明入口类 |

因此 `drivers.json` 保留 `drivers` 段给 JDBC，新增 `protocols` 段按协议逐条描述协议驱动。两者共用同一套
驱动目录、`meta.json`、共享类库池、镜像列表和下载链路，也都**不随应用发布**、都从安装页安装。

**声明以协议为维度，不以「包」为维度。** Telnet、RSH、RLogin、FTP 共用 `commons-net` 这一个制品，
但它们是四个独立协议，各自声明一条；S3 也只对应 `s3` 一个协议。同名 jar 落到共享池后只有一份，
所以「多声明几条」不会重复下载，也不会把协议关系搅混。

## 2. 分层

```
base-common  cn.oyzh.common.driver          （协议无关）
  DriverProtocol        协议枚举：是否内置、默认版本策略
  DriverDefinition      驱动定义接口（id / maven / 依赖模式 / 制品 / 排除 / JDK 目标）
  DriverVersionEntry    已安装版本接口（version / source / jarDir / entryClass / depFiles / installed）
  DriverPackage         协议驱动清单模型（协议 + 绑定版本 + 类库 + 入口类 + 策略），一个协议一份
  DriverCoordinate      坐标解析与仓库直链
  DriverArtifact        显式声明的附加制品
  DriverMirror          镜像
  DriverDownloader      多镜像下载、探测、版本枚举
  DriverDependencyResolver  POM 依赖解析
  DriverArtifactResolver    安装期制品清单
  DriverClassLoader     隔离加载器（child-first / shared-with-parent）
  DriverLayout          版本目录命名与解析（所有协议共用）
  DriverJars            jar 版本读取、目录内 jar 列举
  DriverLeaseTracker    活动连接租约（卸载前必须为 0）
  DriverVersionPolicy   版本策略：exact / prefix / min / none
  DriverVersionStatus   结论：match / outdated / newer / missing / unknown / unchecked
  DriverVersionCheck    单个包的结论（含 strict 是否阻断）
  DriverPackages        锚点类版本探测 + 结论构造
  DriverPackageInstaller 协议驱动安装（下载 → 共享池 → 目录 → meta.json）
  DriverVersions        版本号自然比较

fx-db  cn.oyzh.fx.db.driver                 （JDBC 专有）
  JdbcDriver implements DriverDefinition     + type / urlPatterns / driverClass / 服务端版本区间
  JdbcDriverVersion implements DriverVersionEntry
  JdbcDriverRegistry                         只接管 protocol=jdbc 的版本目录
  JdbcDriverManager                          java.sql.Driver、acceptsURL、DatabaseMetaData 诊断
  JdbcDriverUtil                             services 探测、数据库类型推断、JDK 兼容

easyshell  cn.oyzh.easyshell.driver
  ShellJdbcDriverContext      JDBC 上下文（驱动目录、种子清单、缺失驱动引导）
  ShellProtocolDriverRegistry protocols 段加载 + 已安装版本解析 + 结论 + 安装/移除入口
  ShellProtocolDriverGuard    启动校验、连接前校验、文案组装
  ShellDriverItem             驱动页统一行模型（JDBC 与协议同一张表）
```

关键约束：

- `DriverLayout` 是所有协议唯一的目录命名规则，`驱动标识-来源-版本号[-jdkX]`，元数据固定 `meta.json`。
- `JdbcDriverRegistry` 扫描驱动目录时**跳过 `protocols` 不含 `jdbc`** 的目录，避免把 smb/s3 的版本目录当成 JDBC 驱动。
- `DriverLeaseTracker` 统一租约计数，JDBC 与后续外置的协议共用同一套卸载前置条件。

## 3. 清单格式

`../src/main/resources/driver/drivers.json`（schemaVersion 15）：

```json
{
  "schemaVersion": 15,
  "mirrors": [ ... ],
  "drivers": [ ... JDBC ... ],
  "protocols": [
    {
      "id": "telnet",
      "name": "Telnet",
      "protocols": ["telnet"],
      "version": "3.13.0",
      "versions": ["3.13.0", "3.11.1"],
      "maven": "commons-net:commons-net:{version}",
      "driverClass": "org.apache.commons.net.telnet.TelnetClient",
      "dependencyMode": "declared",
      "libraries": ["commons-net:commons-net:{version}"],
      "policy": "exact",
      "strict": false,
      "notes": "Telnet uses commons-net; the jar is shared with RSH, RLogin and FTP through the library pool"
    }
  ]
}
```

字段说明：

| 字段 | 说明 |
| --- | --- |
| `id` | 协议标识，与连接类型归一后的协议一致（`s3`、`telnet`…） |
| `protocols` | 该驱动服务的协议；协议驱动只服务自己，`drivers` 段里 JDBC 固定为 `["jdbc"]`。**全清单只有这一种写法**，没有单数 `protocol` |
| `version` | 应用推荐的版本，也是版本一致性校验的期望版本 |
| `versions` | 允许安装的其他版本（推荐版本不必重复写，会自动补齐）。声明多个版本即多版本并存，与 JDBC 一致；只声明一个版本时安装新版本会替换旧目录 |
| `maven` | 主制品坐标，`{version}` 会替换为所选版本 |
| `driverClass` | 驱动入口类，与 JDBC 清单同名字段；写进元数据时字段名为 `anchorClass` |
| `dependencyMode` | `pom` 按真实 POM 解析依赖；`declared` 只用 `libraries` / `artifacts` |
| `libraries` | 显式声明该协议需要的类库坐标；非空时直接使用，不再解析依赖树。主制品与驱动同版本时**必须写 `{version}` 占位**，否则换版本仍会下载旧 jar；共享池按坐标去重，多个协议声明同一个 jar 也只有一份 |
| `artifacts` | `declared` 模式下的附加制品，可写死版本 |
| `exclusions` | 解析时排除的传递依赖（smbj 排除 BouncyCastle、minio 排除 okhttp） |
| `vendors` | 后端/厂商标签，只参与搜索，不显示成标签（MinIO、COS、OSS、OBS 都是 `s3` 协议的后端） |
| `targets` | 按版本声明「该版本支持的服务端范围」：`{ "4.7.2": { "serverMin": "2.6", "serverMaxExclusive": "8.3" } }`。`serverMin` 含、`serverMaxExclusive` 不含，两个都空表示不限制；驱动页与安装页据此显示 `2.6+`，元数据里也会带上这两个字段。可选的 `notes` 只留给历史清单——清单是静态资源，写进去的文案跟不上界面语言，新条目一律只用范围表达 |
| `policy` | `exact` / `prefix` / `min` / `none` |
| `strict` | 严格模式开关：开启后不认「构建类路径已有类库」这条开发态兜底（`devFallback`），用于验收缺驱动安装链路 |
| `jdkTarget` | 可选，声明最低 JDK 版本 |

当前清单推荐版本：mongodb-driver-sync 4.11.5、jedis 8.1.0、valkey-java 5.5.0、jSerialComm 2.11.4、
smbj 0.15.0、minio 9.0.4（含 okhttp-jvm 5.5.1 / okio-jvm 3.18.1）、sardine 5.13、commons-net 3.13.0、
protobuf-java 4.37.0（mosh，绑定 base-mosh 的编译版本）、jetcd-core 0.8.8（etcdv3，官方 Java 客户端，Maven 中央仓库最新稳定版）。
netty 类库（jfxvnc 与 etcdv3 共用）全工程统一由 pom 的 `netty-bom` 锁定为 4.2.16.Final。
允许并存的第二版本（`versions`）：mongodb 4.7.2 / 5.17.0、jedis 5.2.0、jSerialComm 2.11.0、
smbj 0.14.0、sardine 5.12、commons-net 3.11.1（Telnet/RSH/RLogin/FTP 共用）。s3、http 与 mosh 只声明一个版本。

MongoDB 是唯一需要**三条版本线**的协议。服务端下限被驱动抬过两次，而代理能力又在第三个门槛才出现，
三者不在同一个版本上：

| 驱动线 | 最低服务端 | 官方 SOCKS5 代理 | 说明 |
|---|---|---|---|
| **4.7.2**（老服务端线，可选安装） | MongoDB **2.6**（wire 2） | 否 | 4.8.0 起下限抬到 3.6，所以 3.0/3.2/3.4 只有这条线能连 |
| **4.11.5**（清单默认 / 编译目标） | MongoDB 3.6（wire 6） | 是（4.11.0 引入 `ProxySettings`） | 3.6~8.x 都能连，且是「TLS + 代理」的最低门槛 |
| 5.17.0 | MongoDB 4.2（wire 8） | 是 | 8.x/9.0 特性完整；5.x 删掉了 `streamFactoryFactory` |

清单声明 `policy: none`（三条线都是合法安装，不做强制比对），由用户按服务端版本选。
**「按服务端选线」这件事必须能被看见**，否则等于把三条互不兼容的驱动塞给用户自己猜，所以清单里
用 `targets` 逐条声明服务端范围（`4.7.2 → 2.6+`、`4.11.5 → 3.6+`、`5.17.0 → 4.2+`），
驱动管理把它显示在安装页的版本下拉（`4.11.5  ·  MongoDB 3.6+`）与副标题、
版本列表页的「支持服务端」列——驱动主列表不显示，那里一行只讲一个驱动。

需要注意**多版本并存 ≠ 多版本同时生效**：协议驱动的 jar 是在应用启动时接进应用类路径的
（见 `ShellDriverClassLoaders`），一个进程只接得下一套。所以驱动页把三个版本概念拆成三列：
「已安装版本」列出装过的全部版本号（zookeeper 装了 3.4 与 3.10 就显示 `3.10.0, 3.4.14`），
「要求版本」是驱动文件声明的那一个（zookeeper `3.10.0`、mongodb `4.11.5`），
「默认版本」才是现在实际在用的那一个（协议取生效版本、JDBC 取用户设的默认版本）。
服务端范围只在版本列表页逐行给出，主列表不占这一列。

协议驱动生效版本由 `ShellProtocolDriverRegistry#representativeVersion` 判定，顺序是
**用户指定的默认版本 → 清单声明的版本（装了才算）→ 已装最高版本**。JDBC 的自动选择由
`ShellJdbcDriverDefaults#resolve` 按同一顺序解析（`ShellDBProviderConfig#apply` 在连接没钉
版本时用它），所以界面上的「自动 · 版本 X」就是连接真正会用的那一套。

**连接表单的驱动 tab**：JDBC 与全部外部协议（mongodb / redis / valkey / serial / smb / s3 /
http / webdav / telnet / rsh / rlogin / ftp / mosh / zookeeper / etcdv3）都有。JDBC 的下拉第一项是「自动」、
其余是该类型**已安装**的驱动版本（每个版本一个独立类加载器，可以选）；扩展协议的下拉
**只有「自动」一项**——类库接在应用类路径上，一个 JVM 只接得下一套，连接侧选版本没有意义，
要换版本去驱动列表设默认并重启。


- **两种驱动都有「设为默认」**，语义按种类分：协议驱动是「真正接进应用类路径的那一套」，
  JDBC 驱动是「没指定版本的连接默认用哪一个」。记录都写在驱动根目录的 `driver-defaults.json`
  （`{"mongodb":"4.11.5","mysql":"8.0.33"}`，键是协议包 id 或 JDBC 驱动 id），只动一个文件；
  删掉该版本目录时记录会一起清掉，记录指向一个没装的版本时回落到清单策略/已装版本，
  不让整条协议因为一条记录变得不可用。历史文件名 `protocol-defaults.json` 仍可读，改名不丢记录。
- 版本列表**两类驱动都只列已安装的版本**：还没装的版本由主列表的安装按钮引导，列在这里只会
  占满未安装的空行。**「设为默认」只对已安装的版本显示**，已经是默认的那个保持同样文案、
  置灰不可点——同一件事只有一句说法，点不动就说明「正在用它」。
- **JDBC 换默认版本不重启**：每套 jar 有独立的类加载器，记录只影响之后新开的连接
  （`ShellDBProviderConfig#apply` 在连接是「自动选择」时按默认版本钉死 driverId + version）；
  连接本身没钉版本，用户没设过默认时行为不变，仍旧跟清单走。
- **协议驱动换版本必然要重启**：jar 一旦被应用加载器定义就固定了，`append` 只增不减，
  所以切换后弹窗提示「重启后生效」，**不强制重启**（用户可能正连着别的库）。
  「换没换」按 `ShellProtocolDriverRegistry#activeVersion(protocol)` 判断（跨驱动线取当前在跑的版本），
  只看单条线会把跨线切换误判成「版本没变、不用重启」。
- 安装页装协议驱动也会把它写成默认：装了哪个版本就是要用哪个版本，否则会出现
  「装完重启又变回旧版本」的困惑。只有真的换了一套 jar 时才提示重启（首次安装不需要）。

**一个协议只接一套类库**：多版本是在同一条驱动声明内部挑一个（`representativeVersion`：
默认记录 → 清单推荐版本 → 已装最高），启动时 `ShellDriverClassLoaders#appendableDrivers`
每个协议只接当前驱动线的那一套——接两套等于让先命中者胜。**不是每条候选版本一条驱动线**：
zookeeper 曾经拆成 `zookeeper` / `zookeeper34` 两条（3.5+ 与 3.4），后来并回一条声明下的
两个版本（`3.10.0`、`3.4.14`）——类加载器本来就只接得下同一批全限定名，拆成两条除了让
「设为默认」跨线判重之外没有收益。合并留下的两处兼容：

- 老目录（`zookeeper34-remote-3.4.14`）的元数据标识不是 `zookeeper`，靠「单协议目录 + 该协议
  只有一条声明」的 loose 匹配接住，用户不用重装；
- 老默认记录记在 `zookeeper34` 键上，`ShellDriverDefaults#LEGACY_IDS` 兜底读一次，写新记录时
  顺手清掉旧键。

服务端范围按版本声明在 `targets` 里：`3.10.0 → 3.5+`、`3.4.14 → <3.5`（3.5 以下全部，含 3.4
及更早的 3.3/3.2——3.4 客户端没有下限，写 `3.4 ~ <3.5` 会窄报范围）。驱动页一行只显示一个
范围（未安装 `3.5+`，装了 3.4.14 则 `<3.5`），各已装版本的范围在版本列表页逐行显示。

类库清单可以**按版本覆盖**（`versionLibraries`）：3.10 把 jute 拆成独立制品 `zookeeper-jute`，
3.4 内联在 `zookeeper` 里、仓库里根本没有 `zookeeper-jute:3.4.14`，所以 3.4 的清单去掉 jute
（`DriverPackage#librariesFor(version)`，安装器按版本取）。

JDBC 的多版本不在这套「只能生效一套」的约束里：它按「驱动 ID + 版本」隔离加载
（`Class.forName(name, true, loader)`），每个连接可以各用一个版本、同时生效，这也是协议驱动做不到的
（业务代码编译期就 `import` 了三方类库，子加载器只会得到两份同名类）。

连不上时由 `ShellMongoDriverCompat` 把 `MongoIncompatibleDriverException` 翻译成提示，
按异常里的服务端 wire 版本推荐该换哪条线（wire < 6 推 4.7.2，否则推 4.11.5），
并在提示里带上目标线的服务端范围（`4.7.2 (MongoDB 2.6+)`），让用户能判断换过去连不连得上。

**代理怎么跨三条线**：编译目标是默认的 4.11.5（4.7.2 老线靠运行期反射兼容，不在编译期引用），
而 `applyToProxySettings` 只有 4.11+ 有、
`streamFactoryFactory` 只有 4.x 有，所以两条路都不能写死。这套分派属于「驱动适配」而非桌面端逻辑，
实现在 **`base-mongodb` 的 `cn.oyzh.mongodb.proxy`**（`MongoProxySupport` 对外的门面）：
运行期用「`com.mongodb.connection.ProxySettings` 类是否存在」判定，存在则反射调官方入口
（`MongoNativeProxy`），不存在则反射挂自定义 `StreamFactoryFactory`（`MongoLegacyProxy` +
`MongoProxySocketFactory`，socket 由 `base-common` 的 `ProxyUtil#createSocket` 建，
`connect` 做成空操作避免驱动的二次 connect）。easyshell 只留 `ShellMongoProxySupport`
做「`ShellProxyConfig` → `MongoProxyConfig`」映射与文案翻译。
代价：4.7.2 这条线在「TLS + 代理」上拿不到 —— 驱动在 SSL 分支会用 `SslSettings` 里的
SocketFactory 顶掉自定义工厂，此时抛 `MongoProxyTlsUnsupportedException`，界面提示换 4.11.5。

对象存储整族是**一个** `s3` 协议：`s3` 那条声明的 `protocols` 为 `["s3"]`，
`vendors` 为 `["minio", "cos", "oss", "obs", "rustfs"]`。MinIO、COS、OSS、OBS 不是协议，
而是同一套接入代码（`ShellS3ClientV2` 里的厂商分支）支持的后端，所以它们不出现在
`protocols` 里——否则驱动页会把后端误读成协议。

连接类型到协议的归一在 `ShellProtocolDriverRegistry.protocolOf`：`S3/Minio/COS/OSS/OBS` 都落到
`s3`，因此连接前校验、驱动页状态、安装动作都指向同一条声明。

`http` 是独立协议、独立声明，依赖 `okhttp-jvm` 与 `org.brotli:dec`（Brotli 响应解压，
`ShellHttpUtil` 直接用 `BrotliInputStream`）。`brotli` 的版本与驱动版本无关，所以这一条写死
`0.1.2`，不用 `{version}` 占位。当前 HTTP 客户端仍是 okhttp 实现，改 JDK `HttpClient` 是另一件事，
届时只改 http 这条声明的 `maven` / `libraries`。

驱动页的协议列**只显示协议标签**：`s3` 那一行就一个 `s3` 标签。厂商是同一协议的后端，
不是协议，所以 `minio`/`cos`/`oss`/`obs`/`rustfs` 不进标签（只在搜索里能命中）。

随应用实现的协议（ssh/sftp/vnc/rdp/x11）在 `DriverProtocol` 里标记 `bundled`，
不进 `protocols` 段，也不参与驱动安装与校验。zookeeper 与 mosh 曾在此列，现在都已改为外置驱动：
zookeeper 外置整个官方类库，mosh 只外置独占的 protobuf 运行库（实现代码仍随包发布）。

## 4. 「已安装版本」怎么来

`ShellProtocolDriverRegistry#check` 只认驱动目录：

1. 扫描驱动目录，先按 `meta.json` 的 `id` 命中协议标识取 `version`；`id` 对不上时只接受
   **单协议目录**（`protocols` 只有一个且命中）。共享目录（早期把 `s3` 与 `http` 写在同一个包里的
   `s3-minio-*`）不能算任何一个协议的已安装版本——否则协议之间会串版本，`http` 会显示成 minio 的版本号；
2. 找不到目录：结论 `MISSING`（未安装）。协议驱动不随应用发布（应用只在编译期引用 provider，
   打包时移除），所以「未安装」是默认状态，需要用户从驱动页安装。

`DriverPackages.classpathVersion(anchorClass)` 只用于诊断：读锚点类所在 jar 的清单版本，
帮助排查「驱动目录里的 jar 与清单声明不一致」，不参与判定，因此开发态也不会误报。

## 5. 结论与提醒

| 状态 | 含义 | needsAttention | 真实使用时 |
| --- | --- | --- | --- |
| `MATCH` | 与绑定版本一致 | 否 | 放行 |
| `OUTDATED` | 已装版本低于绑定版本 | 是 | 打开升级页并拦截 |
| `NEWER` | 已装版本高于绑定版本（该升级应用了） | 是 | 打开升级页并拦截 |
| `MISSING` | 未安装 | 是 | 打开安装页并拦截（开发态类路径兜底除外） |
| `UNKNOWN_VERSION` | 版本无法识别 | 是 | 打开升级页并拦截 |
| `UNCHECKED` | 策略为 `none` | 否 | 放行 |

除版本一致性外，协议驱动还区分**失效（`INVALID`）**：`meta.json` 还在，但它引用的共享类库池
文件部分缺失、全部缺失、大小与记录不一致，或元数据缺失/损坏等异常，都归为失效。失效不是未安装：
驱动列表保留该行并显示「失效」，不再显示「已安装」，行内操作切为「升级」打开升级页重新安装，
顶部「一键升级」也纳入失效且可下载的协议驱动；连接前守卫先于版本判断拦截失效驱动并打开升级页。
同一驱动还有完好版本时，只有损坏的那一版在版本列表中标为失效（仍可打开目录或移除），整行不判失效。
完整性校验在每次扫描驱动目录时按 `meta.json` 的 `files` 逐项执行（不存在、空文件、大小不符；
老布局回落为版本目录内至少一个非空 jar），具体在 `ShellProtocolDriverRegistry#integrityProblem`。

**强制升级只作用于外置协议驱动（含 LLM 运行库），JDBC 驱动不强制。** 同一应用可能连接
不同版本的数据库服务器，JDBC 驱动按连接独立加载、版本由用户按服务端自行选择，应用不要求
它必须等于清单里的某个版本。`ShellProtocolDriverGuard` 按 `protocols` 声明查找协议，JDBC
连接类型（`Mysql` / `PostgreSQL` / `Oracle` 等）查不到协议声明，连接前校验直接放行，
不会打开安装页或升级页。驱动列表行内只提供「安装」与「列表」按钮；顶部工具栏的
「一键升级」也只处理外置协议驱动，JDBC 不纳入批量升级，连接链路更不会强制触发。

提醒分三层：

1. **启动汇总**：`EasyShellApp#init` 调 `ShellProtocolDriverGuard.verifyAtStartup()`，
   逐条写 `WARN` 日志；`reportStartupProblems()` 目前只写日志，不再在主界面弹汇总窗。
   **只汇总「装了但版本对不上」**（`OUTDATED` / `NEWER` / `UNKNOWN_VERSION`）：用户可能根本不使用
   某个协议，把一堆「未安装」弹出来只会造成噪音，未安装留到连接时引导安装。
2. **驱动页标记与修复**：驱动管理页只有一张表，**列清单里的全部驱动**（JDBC 版本线 + 协议声明，
   未安装也占一行），列出 协议标签 / 已安装版本 / 要求版本 / 默认版本 / **驱动名称** / 来源 / 状态 / 操作。
   驱动类不占列（只参与搜索）：一行讲的是一个驱动，不是某个 jar 里的类；名称用 `displayName()`
   直接给出（MySQL 5.x 与 6+ 本就叫不一样），靠它 + 协议标签区分即可。
   「已安装版本」是扫描到的全部版本号（逗号分隔，从高到低），「要求版本」是驱动文件声明的**那一个**
   （zookeeper `3.10.0`、mongodb `4.11.5`；备选版本在版本列表页挑），「默认版本」是现在实际会被
   使用的那一个（协议 = 生效版本，JDBC = 用户设的版本，没有则 `--`）。要求版本与已安装版本一比得到
   已安装 / 未安装 / 需升级 / 失效（`ShellDriverUnifiedStatusTableColumn` 分色，状态过滤下拉同样
   支持按失效筛选）。备选版本也参与搜索
   （`ShellDriverItem#getDeclaredVersions`），列表只显示一个版本不等于搜不到另一个。
   八列的 `prefWidth` 合计受窗口预设宽约束：不超过 `realWidth - 左右内边距 44 - 边框与竖向滚动条 18`，
   否则表格底部出现横向滚动条；反过来也不能合计太小，否则右侧留下大片空白看着像「操作列太宽」
   （`ShellDriverFxmlTest` 有上下界断言）。
   操作列两个按钮：**安装 / 升级**（未安装是安装，版本与清单不一致是升级，点击打开安装页）
   与**列表**（`ShellDriverVersionController`：该驱动的每个版本一行，在那里设为默认 / 打开 /
   验证 / 移除）。安装与列表按钮都不按状态置灰：装过也能再点安装（重装、换版本由用户自己
   把控），一个版本都没装也能打开列表（空表 + 占位提示，本身就是结论）；只有不能再从仓库
   下载的驱动（本地导入的自定义驱动）才禁用安装。
   **行内「安装 / 升级」不是就地下载**，而是打开安装页（`openInstall`）：安装页默认选中这一行的
   驱动，版本默认落在清单声明的版本上；工具栏「安装」走同一个入口，没选中行时用默认驱动。
   安装页带 `PROP_DRIVER_UPGRADE` 属性时标题与主按钮切为「升级」，默认仍是「安装」。
   操作列两个按钮保持（失效状态的安装/升级入口也打开带「升级」的安装页）。
   按钮都按首选宽度占位（`minWidth = USE_PREF_SIZE`），列宽不够也不会把「安装 / 列表」
   压成省略号，列表按钮用列表图标（`ListSVGGlyph`）而不是验证图标。
   **工具栏「一键升级」是批量操作**：针对当前已安装且需要升级（含失效）的外置协议驱动
   （`ShellDriverItem#isProtocolUpgrade()`：协议驱动 + `UPGRADE`/`INVALID` + 可从仓库下载），
   逐个顺序下载并切换到清单要求的版本；JDBC 驱动允许按服务端版本自行选择，不纳入批量升级。
   没有目标时按钮置灰；升级期间在工具栏下方显示进度卡片（当前驱动 `i/n` 文案 + 总体进度条），
   同时禁用表格、搜索框、类型/状态过滤、导入、刷新、安装与一键升级按钮，防止中途改筛选或误操作；
   完成后隐藏进度卡片、恢复控件并刷新列表，失败项汇总报错；
   任一协议升级换了 jar 时统一提示一次重启。协议升级与安装页的协议安装共用
   `ShellProtocolDriverInstallFlow#install`（下载、清守卫缓存、接类路径、自检、写默认版本、
   判断是否换套需要重启），避免两条入口收尾步骤走偏。
   升级不再弹「建议升级」之类的确认或提示条，动作本身就是用户点的，失败才报错。
3. **连接时校验（真实使用）**：挂在 `ShellEventUtil#connectionOpened`——双击、展开节点、复制
   会话、派生 SFTP 全部经过这一个入口，因此不需要在各协议里逐个插桩。**启动时**
   `verifyAtStartup()` 只把不一致写进日志汇总，不弹窗、不阻断。**真正发起连接**时按协议校验：
   版本一致或 `policy=none` 直接放行（结论按协议在会话内缓存，装完驱动后 `forget(protocol)`
   失效）；`MISSING` 不弹窗、直接打开安装页（与 JDBC 缺失驱动的处理一致）并拦截本次连接；
   `OUTDATED` / `NEWER` / `UNKNOWN_VERSION` 直接打开升级页（调用
   `openInstall(driverId, true)`，标题与主按钮切为「升级」、默认落在清单要求版本上）并拦截。
   **失效驱动**（`ShellProtocolDriverRegistry#invalid`：有安装记录但文件缺失/损坏）在版本判断前
   直接打开升级页重新安装并拦截；启动时也会把失效项写进日志汇总。
   外置类库与应用编译期强绑定，错版本可能缺类或缺方法，不能先放行再等业务报错；用户关掉页面后
   再次操作仍会回到对应页面。若协议入口类**仍能从应用类路径加载**（`classpathAvailable`：
   开发态协议类库本来就是 `compile` 作用域、写在构建类路径上），`MISSING` 才直接放行，避免把
   本来能跑的连接挡在门外；启动参数加 `-Deasyshell.driver.strict=true` 可以关掉这条兜底
   （`devFallback`），**在开发环境按发行包的判定走一遍「缺驱动 → 引导安装 → 装完生效」**。
   `verifyBeforeChat` 对 LLM 运行库沿用同一套校验：未安装打开安装页，版本不一致打开升级页，
   已装但本轮进程加载不到入口类也不展开聊天面板。

## 5.1 安装与升级

### 5.1.1 共享类库池

所有协议驱动需要的 jar 统一放在驱动根目录的 `lib/` 下，按 Maven 仓库习惯组织：

```
drivers/
  lib/com.squareup.okhttp3/okhttp-jvm/5.5.1/okhttp-jvm-5.5.1.jar
  lib/io.minio/minio/9.0.4/minio-9.0.4.jar
  commons-net-remote-3.13.0/meta.json     # 包目录只放元数据
```

- 同一坐标同一版本在池中只有一份，多个协议引用同一个 jar 时不重复下载、不重复占盘；
- 按坐标定位、只增不覆盖，所以两个包可以同时引用同一 artifact 的不同版本；
- `DriverLibrary.path/resolve/relative/ready` 负责路径换算与就绪校验，路径始终限制在驱动根目录内。

驱动目录不再存 jar：它只有 `meta.json`，用 `files` 声明需要哪些类库：

```json
"files": [
  { "coordinate": "commons-net:commons-net:3.13.0",
    "path": "lib/commons-net/commons-net/3.13.0/commons-net-3.13.0.jar",
    "size": 337311 }
]
```

`files` 是**类加载器的成员清单**：类加载器按它组装，而不是把驱动目录里有什么就加载什么。
这也把「用户手动丢进目录的 jar 会被一起加载」这个隐式行为消掉了。

### 5.1.2 安装流程

`DriverPackageInstaller.install(driversDir, base, mirrors, package, version, progress)`：

1. 解析制品：清单有 `libraries` 就按声明取，否则 `pom` 解析真实依赖、`declared` 用 `artifacts`；按坐标去重；
   `pom` 路径先把自己声明里的 `{version}` 占位替换成绑定版本再解析（否则 `redis.clients:jedis:{version}`
   会被判成非法坐标），子模块 POM 缺 `<version>` 时 `project.version` 回落到 POM 自身坐标版本，
   这样 `dependencyManagement` 里用 `${project.version}` 管的版本（如 `jaxb-core` 的 `txw2`）才取得到；
2. 逐个比对共享池：已存在且大小正常 → 计入 `reused`，跳过下载；
3. 缺的下到 `lib/...` 的 `.tmp` 再原子 `move`，成功后计入 `downloaded`；
4. **类库全部就绪后**才写 `meta.json`；只声明一个版本时才删除同 `id` 的旧版本目录
   （`removeOtherVersions`），避免下载失败把原有安装毁掉；声明了多个版本则与 JDBC 一样并存；
5. `Installed` 返回 `dir / version / coordinate / jarFile / files / reused / downloaded`，
   驱动页可据此提示「复用 N 个、下载 M 个」。

版本必须是清单 `declaredVersions()` 里的一个，否则直接拒绝（协议类库与接入代码强绑定，
随手装一个版本只会一连就炸）。安装目录按版本分开，`s3-remote-9.0.4` 与 `s3-remote-8.5.17`
可以并存。代表版本（真正接进类路径的那一套）的解析顺序是
**用户设的默认版本 → 清单声明的版本（装了才算）→ 已装最高**；`policy=none` 只表示
「装哪条线都不算错」（mongodb 三条线各自连不同代服务端），不表示「随便挑一条」。

移除按版本进行（驱动页「列表」里逐个移除），只删该版本目录，**不动共享池里的 jar**：
同一个 jar 可能还被 Telnet / RSH / RLogin / FTP 里的其他协议引用，删掉会让它们一起失效。

### 5.1.3 本地导入

导入页与安装页的目标下拉同时包含数据库类型与清单里的协议：

- 选数据库类型：沿用原来的 JDBC 导入/安装，版本自由；
- 选协议：`ShellProtocolDriverRegistry.importLocal` 读 jar 清单版本，必须命中清单
  `declaredVersions()` 中的一个，否则拒绝并提示声明的版本集合。通过后 jar 复制进共享池，
  驱动目录写 `meta.json`（`source=local`）。
- 安装页选协议时**不查询仓库可用版本**，版本一栏就是清单声明的版本列表（声明了几个版本
  才能装几个版本，仓库里还有别的版本也不列）；选协议后默认选中推荐版本。
- 安装页选数据库类型时照旧从仓库拉全部可用版本，但**默认选中清单声明的版本**并排在第一位
  （`applyVersions` 先插入 `driver.version()`），避免默认装到与驱动页「要求版本」不一致的版本。

### 5.1.4 连接页里的驱动选择

JDBC 连接的新增/编辑页有「驱动」tab（`ShellDriverProviderPane`），下拉第一项是
**自动选择**，后面是当前类型已安装的版本：

- 自动选择 = 不写死驱动与版本，运行期按连接类型取驱动，并**优先使用清单声明的版本**
  （`DBConnManager#resolveProvider` 的排序键），所以升级清单/驱动后不用回头改每条连接；
- 选了具体版本：写进连接的 extra（`jdbc.driver.id/version/source`）；
- 已选版本后来被移除：`select()` 找不到就回落到自动选择，不会留下指向不存在版本的配置。

扩展协议驱动目前由全局驱动目录统一提供，连接页还没有按连接选版本的入口（类库外置到
连接级 ClassLoader 之后再加）。

## 6. 类库外置（打包已切换，源码保留 compile 作用域）

`../pom.xml` 里下面这些依赖**保持 `compile` 作用域**，同时逐个写进
`spring-boot-maven-plugin` 的 `<excludes>`，由 repackage 阶段把它们从 `BOOT-INF/lib` 剪掉：

| 依赖 | 服务的协议 |
| --- | --- |
| `org.brotli:dec` | http（Brotli 响应解压） |
| `com.squareup.okhttp3:okhttp-jvm`、`com.squareup.okio:okio-jvm` | http、s3 |
| `io.minio:minio`、`com.carrotsearch.thirdparty:simple-xml-safe`、`org.xerial.snappy:snappy-java` | s3 |
| `com.hierynomus:smbj`、`com.hierynomus:asn-one`、`net.engio:mbassador` | smb |
| `redis.clients:jedis`、`redis.clients.authentication:redis-authx-core`、`org.apache.commons:commons-pool2`、`org.json:json` | redis、valkey |
| `io.valkey:valkey-java` | valkey |
| `com.fazecast:jSerialComm` | serial |
| `com.github.lookfirst:sardine` + jaxb 链（`jakarta.xml.bind-api`、`jakarta.activation-api`、`jaxb-runtime`、`jaxb-core`、`txw2`、`angus-activation`、`istack-commons-runtime`） | webdav |
| `commons-net:commons-net` | telnet / rsh / rlogin / ftp |
| `com.google.protobuf:protobuf-java` | mosh |
| `org.mongodb:mongodb-driver-sync`、`mongodb-driver-core`、`bson`、`bson-record-codec` | mongodb |
| `io.etcd:jetcd-core`/`api`/`common`/`grpc`、`io.grpc:*`（8 个）、`io.vertx:vertx-core`/`vertx-grpc`、`io.perfmark:perfmark-api`、`com.google.api.grpc:proto-google-common-protos`、`dev.failsafe:failsafe` | etcdv3 |
| `io.netty:*`（统一 4.2.16.Final：codec-base/codec-compression/codec-dns/codec-http2/resolver-dns/tcnative-classes 等） | jfxvnc（VNC 外置运行库）、etcdv3 |

传递依赖只会排除「发行包里没有其他使用者」的那些：gson（tm4java）、kotlin-stdlib（fx-tty/pty4j）、
jackson（langchain4j/curator）、error_prone_annotations、httpclient/httpcore/commons-logging
（Gist 同步）仍随包。另外把 PostgreSQL 驱动的传递注解库 checker-qual 一并剪掉（provided，运行期用不到）。

mosh 这条是「代码留包、依赖外置」：`base-mosh` 的实现类与 `ShellMosh*` 随包发布，只有
`protobuf-java:4.37.0`（约 1.76 MiB）由驱动目录提供。清单的 `driverClass` 必须写
`com.google.protobuf.ByteString` 而不是 `org.mosh4j.*`——否则守卫看到实现代码本来就在包里，
会把类库误判为可用，永远不引导安装。BC 虽然也被 mosh 的 `SspCipher` 使用，但
`EasyShellApp`、`base-ssh`、jsch、fx-rdp、POI 都依赖它，不能随 mosh 一起外置。

`mvn package` 后上表类库全部消失。当前 1.2.7 实测把 protobuf-java 外置后，
fat JAR 从 107,118,867 B 降到 105,279,734 B（少 1,839,133 B），
`BOOT-INF/lib` 不再包含 `protobuf-java-*.jar`。
MongoDB 也纳入驱动体系：`drivers.json` 的 mongodb 条目显式声明 sync/core/bson/record-codec/snappy，
共享池按坐标去重。`base-mongodb` 已从「同名类补丁」改为**驱动适配模块**：
它的旧补丁类（`ConnectionString`/`SocketSettings`/`SocketStream`）会压住驱动目录里的新驱动
（装 5.x 直接 `NoSuchMethodError: ConnectionString.getMaxAdaptiveRetries`），已移出编译路径
（`src/legacy`，仅备查）；现在模块只产出 `cn.oyzh.mongodb.proxy`，用自定义 `StreamFactoryFactory`
接管 4.7.2 的建连、用官方 `ProxySettings` 接管 4.11+，不覆盖任何驱动类，三条线可在同一进程切换。

### 6.1 为什么不是 `provided`

`provided` 只保证「编译期可见」，**不会进开发态的运行类路径**（IDE 直跑、`mvn exec:java`
不勾 provided 时都看不到）。而协议业务类在编译期就 `import` 了 jedis / minio / smbj，运行期
一解析就 `NoClassDefFoundError`；更麻烦的是 JDK 9+ 的应用类加载器是
`jdk.internal.loader.ClassLoaders$AppClassLoader`（不是 `URLClassLoader`），运行期无法追加
jar，JDK 21 起动态加载 agent 默认也被禁，所以「开发态先缺类、再靠追加补救」这条路本身不通。
结论：**开发态必须让构建类路径自带这些库**，`compile`（缺省作用域）就是这个意思。

发行包仍然不带它们，靠的是 `<excludes>` 而不是 scope——所以两条路各自成立：
开发态「库来自构建类路径」，发行包「库来自驱动目录 + 追加」。把 9 个协议库从 `provided`
改回 `compile` 时 `BOOT-INF/lib` 清单没有变化；随后把纯协议传递依赖也写进 `<excludes>`，
包体从 125 个 jar 降到 108 个（gson、kotlin-stdlib、jackson 等被打包模块复用的库保留）。

`ProtocolLibraryClasspathTest` 把这两条锁住：清单（`drivers.json`）里的协议主制品必须在构建类路径上可见
（直接声明在 easyshell pom 的按 scope 判断、不能是 `provided`；未直接声明的如官方 zk 由 compile 的
`base-zookeeper` 传递提供，则实际加载一次 `driverClass` 确认），且主制品与全部 `libraries` 都必须出现在
`excludes` 里。判断口径是「类在不在构建类路径上」，不是「写没写在 easyshell 的 pom 里」——
后者会把靠传递依赖的 zk 误报成缺依赖。

### 6.2 jar 怎么进入类加载器

「装好的 jar 怎么进入类加载器」已经落地（`ShellDriverClassLoaders` + `LauncherClassLoader`）：

- **为什么不能另起子加载器**：JDBC 驱动可以「用哪个加载器由自己指定」
  （`Class.forName(name, true, loader)`），换加载器即可；协议驱动不行——业务代码编译期就
  `import` 了 jedis / minio / smbj，运行期解析这些依赖的是「定义业务类的那个加载器」。
  另起子加载器加载客户端类，会让同一个类出现两份（业务侧一强转就 `ClassCastException`），
  所以只能把 jar 接进应用类路径本身。
- **启动器**：`base-pkg` 的 `LauncherClassLoader`（标准 `URLClassLoader` 的子类，只多一个
  `append`/`appendAll`）替换了原来的 `new URLClassLoader(...)`，并随启动器一起注入发行包
  （`CompactJarBuilder(V2)#addRuntimeClasses` 的注入清单里加了一项）。
- **业务侧**：`ShellDriverClassLoaders.append(pkg)` 取「代表版本」目录的 jar
  （**用户设为默认的版本优先**，没指定才按清单策略挑，多版本并存也只接一套），
  `DriverLibrary#installedJars` 按 `meta.json` 的 `files` 引用清单解析，老格式目录回落成
  「目录里的 jar 全要」。调用点：启动时（`EasyShellApp#init`）、装完驱动、导入本地 jar、
  以及连接前校验发现类还没接上时补一次。
- **两条路径的差异只在「库从哪来」**：发行包是可追加的 `LauncherClassLoader`，装完即生效；
  开发态是 `AppClassLoader`，不可追加，但类库本来就在构建类路径上，所以**同样装完即用、
  不需要重启、不需要任何 IDE 配置**。`appenderAvailable()` 记录「当前加载器能不能追加」，
  不能追加时只写 debug 日志（不再提示用户去勾 provided）。
- **开发环境怎么验证「库真的来自驱动目录」**：`selfCheck(pkg)` 只把驱动目录里的 jar 接进一个
  父加载器为 platform 的临时 `URLClassLoader`，应用类路径一概不可见；能加载出入口类，就说明
  这套 jar 自己完整（不靠构建类路径兜底），等价于发行包「首次追加」要达到的效果。启动时
  `selfCheckInstalled()` 跑一遍并写日志，装完驱动也自检一次，缺件的驱动当场暴露。
  再加 `-Deasyshell.driver.strict=true` 就能把「缺驱动 → 引导安装」这条链路在开发环境走通。
- **仍不覆盖**：子进程启动路径（`launchChild` 用 `-cp classpath.jar`）没有追加驱动 jar 的入口，
  当前打包 `-Xshare:off`、未启用 AOT/CDS，所以走的是 in-process 分支；将来启用要补这一步。

S3 与 commons-net 这两组「一个依赖多协议」的情况，现在靠共享池解决：各协议各自声明、
jar 只存一份。外置时逐个协议切换即可，但同一个 jar 的版本必须由同一份清单统一管理
（改版本要一起改，否则共享池里会同时出现两个版本，各自加载一份）。

### 6.3 zk 从 curator 切回原生 ZooKeeper

zk 是内置协议里唯一带「重资产」封装的：原来依赖 `curator-framework` + `curator-client`
（合计 3.16 MB，且通过它拉入 guava）。base-zookeeper 本身就是 ZooKeeper 3.9.2 源码副本，
原生 API 齐备，所以这一轮把 curator 整层去掉，业务代码直接用原生 `ZooKeeper`：

| curator 能力 | 原生等价 |
| --- | --- |
| `create().creatingParentsIfNeeded()` | `ZooKeeper#create` + `ShellZKClient#createParents`（从浅到深建父） |
| `delete().deletingChildrenIfNeeded().guaranteed()` | `ShellZKClient#deleteInner` 递归删除 + 版本参数 |
| `getData/setData/getACL/setACL/getChildren/checkExists/sync` | ZooKeeper 同名方法（一对一） |
| `blockUntilConnected` / `getState` | `Watcher` + `CountDownLatch` / `ZooKeeper.States` |
| `getCurrentConfig` | `getConfig()` + `QuorumPeerConfig.parseDynamicConfig` |
| `framework.authorization(authInfos)` | 显式 `zooKeeper.addAuthInfo("digest", ...)` |

两处行为差异已显式处理：

- **连接状态**：原生 `KeeperState` 没有独立的 RECONNECTED（重连成功仍是 SyncConnected），
  `ShellConnState.valueOfZK` 统一映射为 CONNECTED；`Expired` → CLOSED，`Disconnected/AuthFailed` → INTERRUPTED。
- **TTL 节点**：base-zookeeper 的 `CreateMode` 没有 TTL 模式（curator 靠私有协议实现），
  而全项目 7 处 create 调用都传 null、UI 也没暴露 TTL 选项，所以保留 `ttl` 形参兼容签名、当前不生效。

guava **保留**：s3 的 minio 运行时要用它，且 s3 驱动清单没声明 guava（发行包里的那份就是给外置 minio 用的）。
所以这一轮去掉的是 curator 自身 3.16 MB，`BOOT-INF/lib` 108 → 106，包体 117 MB → 114 MB。

守卫：`ShellZKNativeArchitectureTest`（4 项）锁住「zk 源码与 pom 都不再出现 curator」
（剥离注释后判断，整段保留的旧代码不误判）、原生状态映射、原生 API 可用。
端到端探针起本地 `ZooKeeperServerMain`，验证了连接、递归建父、CRUD、ACL、sync、递归删除全链路。

### 6.4 zk 类库外置（驱动目录提供，两个可选版本）

切回原生 API 之后，`base-zookeeper` 一度是整份 ZooKeeper 源码副本（328 类 / 897 KB），
等于应用里养着一份「我们自己的 zk」。这一轮把它缩成**只剩私有补丁**（46 类 / 70 KB），
官方类库改由驱动目录提供（清单 `zookeeper` 声明，`3.10.0` 与 `3.4.14` 两个版本）：

- 保留的类分两类：①私有补丁 `ZkCompatSupport`（3.9+ 客户端连 3.4 服务端时的
  `create(CONTAINER)` / `getConfig` / `addWatch` / `getAllChildrenNumber` 拦截）、
  `ShellZKClientCnxnSocketNIO`（代理 socket 的薄补丁，继承官方 NIO 实现）；
  ②3.10 里没有、业务代码仍在用的类（`cli/**`、`ZKClientConfig`、`X509Exception`、
  `ClientInfo` 与 jute 的 Csv/Xml 归档）。
- 补丁类按「两版都能跑」写：`ZKClientConfig` 同时提供 3.10 的 `getLong` /
  `isShuffleDnsResponseEnabled` 与 3.4 用到的旧方法，jute 归档补 `getDataSize()`；
  `ReconfigCommand` 的 `parseDynamicConfig` / `reconfig` 用反射适配两版签名。
- 应用类路径优先于驱动 jar，所以这些同名类在两版客户端下都由 base-zookeeper 提供，
  切换版本只换 `org.apache.zookeeper` 的其余部分（`ZooKeeper`/`ClientCnxn`/jute 等）。
- 同版本要求：`org.apache.zookeeper:zookeeper` 与 `zookeeper-jute`（仅 3.10）都按
  `{version}` 占位取；jute 只在 3.10 的清单里出现（见 §驱动清单的 `versionLibraries`）。
- 官方 zk 由 `base-zookeeper` 以 compile 传递进 easyshell 的构建类路径，easyshell pom 不再重复声明
  （避免版本号与 base 的 `${zookeeper.version}` 漂移）。
- 守卫：`ProtocolLibraryClasspathTest` 钉住「清单里声明的类库在构建类路径上可见、不能是 `provided`
  （开发态 IDE 直跑要靠构建类路径）、且必须被发行包 excludes」；`ZkOfficialDriverCompatTest`
  在 3.4.14 / 最新版 Docker 服务端上验证补丁层可用。

### 6.5 etcdv3 外置（jetcd 0.8.8，netty 4.2.16 统一）

etcdv3 协议首版用 JDK `HttpClient` 直连 grpc-gateway（HTTP/JSON），后改为与 ZK/Redis/Mongo 一致的
外置协议驱动：清单 `protocols` 段新增 `id=etcdv3`（`io.etcd:jetcd-core:{version}`，`0.8.8`，`dependencyMode=pom`，
`driverClass=io.etcd.jetcd.Client`），`libraries` 显式列全 34 个运行期制品（jetcd 4、grpc 8、vertx 2、
netty 15、protobuf-java 4.37.0、guava 33.7.2-jre、failsafe 3.3.2、perfmark-api、proto-google-common-protos），
共享的 slf4j-api 保持内置不随驱动安装。pom 中 `jetcd-core` 以 compile 留在构建类路径，上述制品全部写入
`spring-boot-maven-plugin` 的 `<excludes>`（实测 `mvn -o package` 后 `BOOT-INF/lib` 无 jetcd/grpc/vertx/netty/guava/protobuf-java）。

**netty 版本冲突**：jetcd 0.8.8 的 grpc-netty 1.84.0 依赖 netty 4.2.x（`netty-codec-base`/`netty-codec-http2` 4.2.16），
jfxvnc/fx-vnc 原先带 netty 4.1.142（fx-vnc 注释「netty 4.2 与 jfxvnc 二进制不兼容」）。直接混用运行 jetcd 报
`ClassNotFoundException: io.netty.util.LeakPresenceDetector`。解决：pom 增加 `<netty.version>4.2.16.Final</netty.version>`，
`<dependencyManagement>` import `io.netty:netty-bom`，jfxvnc 与 jetcd 共用同一套 netty 4.2.16；
清单里 `jfxvnc` 的 netty 从 10 个 4.1 制品改为 11 个 4.2 制品（去掉 netty-codec，新增 codec-base/codec-compression），
`etcdv3` 列出 15 个 4.2 制品 + `netty-tcnative-classes:2.0.78.Final`。实测真实 VNC 容器 `VncProtocolLiveTest` 在 4.2.16 下握手/渲染通过。

**门控与形态**：EasyShell 对外统一连接类型 `Etcd`（`ShellPrototype.ETCD = "Etcd"`），通过 extras 的 `etcdProtocolVersion` 区分 v3/v2。v3 子版本实现代码（`ShellEtcdV3Client`）随应用发布（与 mosh 相同），只有 jetcd 及中间件类库外置；统一连接类型经 `protocolOf` 归一到 `etcdv3` 命中声明，连接前守卫在 v3 子版本走 `ShellEventUtil.connectionOpened → ShellProtocolDriverGuard.verifyBeforeConnect("etcdv3", ...)` 与新增/编辑表单「测试连接」前置门控，严格模式（`-Deasyshell.driver.strict=true`）下未装驱动直接拦截并打开安装页。v2 子版本由内置 `base-etcd`（JDK `HttpClient`）实现，不声明也不依赖外置驱动，连接前守卫与测试连接都跳过驱动门控。

**能力取舍**（jetcd 0.8.8 边界）：无 `LeaseLeases`/`AuthStatus` RPC，客户端移除租约列表、认证是否启用用
`userList()` 成功/失败推断；无网关前缀概念，旧 `ShellEtcdOptions`（`etcdApiPrefix`）归档到 `../legacy/src/main/java`，
历史连接 extras 中的该字段自动忽略；代理复用 `ShellDBProxyTunnel` 本地隧道，跳板仍走 `SSHJumpForwarder`；
`version()` 优先 HTTP `GET /version` 取集群版本，失败回退 gRPC `statusMember`。

## 7. 验证

- `base/base-common`：`DriverVersionCheckTest`（11 项）覆盖策略、结论、未安装、版本比较、协议绑定。
- `fx-base/fx-db`：`JdbcDriverDependencyResolverTest`、`JdbcDriverMirrorOrderTest` 迁移后通过（合计 53 项，2 项预存在失败与本次改动无关）。
- `base/base-common`：`DriverPackageInstallerTest`（6 项）用本地 fetcher 覆盖共享池落盘、元数据 `files`、
  重装替换旧目录、同版本清残留 jar、多制品一起下载、跨包复用同一 jar、写死坐标。
- 真实下载验证：`commons-net:commons-net:3.13.0` 落到
  `lib/commons-net/commons-net/3.13.0/commons-net-3.13.0.jar`，包目录只有 `meta.json`；
  二次安装 `reused=1, downloaded=0`。
- `easyshell`：`ShellProtocolDriverTest`（15 项）覆盖「每个外部协议都有声明」「共用 jar 的协议各自声明」
  「S3 与 HTTP 各用自己声明的 okhttp」「HTTP 带 Brotli 解压库」「声明版本必须等于运行期链接版本」
  「每个协议都能出结论」「与 JDBC 共用目录布局」「协议类库留在构建类路径上」
  「严格模式忽略构建类路径」「MongoDB 的 sync/core/bson 由清单声明」
  「mosh 用 protobuf 类做锚点、只外置独占的 protobuf-java」
  「zk 一条线两个版本、各自声明服务端范围」「zk 的 jute 只随 3.10 安装」；
  `EtcdV3ExternalDriverDeclarationTest`（5 项）锁定 etcdv3 外置驱动：清单 id/版本 0.8.8/坐标/入口类/`dependencyMode=pom`、
  `libraries` 显式完整（jetcd 4 + grpc 8 + vertx 2 + netty 4.2.16 15 + tcnative/guava/protobuf/failsafe 等，无重复无占位符、不含 slf4j）、
  锚点类 `io.etcd.jetcd.Client` 在构建类路径、统一 `Etcd` 连接类型归一命中声明、空驱动目录 + 严格模式不放行；
  `VNCExternalDriverDeclarationTest`（6 项）的 netty 断言同步到 4.2.16.Final 与 4.2 拆分后的 codec-base/codec-compression；
  `ProtocolLibraryClasspathTest`（2 项）是 pom/清单的一致性守卫：协议主制品在构建类路径上可见
  （直接声明的不得写 `provided`，靠 base 模块传递的按 `driverClass` 实际加载判断），
  且主制品与全部 `libraries` 都必须出现在 `excludes` 里；
  `DriverManifestLeanTest`（3 项）禁止清单重复模型默认值：`policy=exact`、`dependencyMode=declared`、
  `strict=false` 一律不写（mosh 条目因此只保留坐标、锚点与 `libraries`）；
  `ShellProtocolDriverRegistryTest`（16 项）覆盖安装识别、版本偏低、元数据只认 `protocols`、JDBC 目录不误认、
  多版本并存与按版本移除、拒绝未声明版本、移除只删目录并保留共享 jar，
  「mongodb 三条线都装好后，默认版本决定实际接哪一套 jar（切换后 `versionDir` 跟着变、
  删掉默认版本会清记录并回落）」，以及「zk 一条线两个版本只有一个生效（只接一套 jar、设默认后生效版本跟着换）」
  和「合并前装下的 `zookeeper34` 目录仍被这条线认作 3.4.14」；
  `ShellJdbcDriverCoreTest`（24 项）、`Db2DriverManifestTest`（5 项）、`ShellDriverInstallControllerTest`（4 项）、
  `ShellDriverFxmlTest`（2 项）、`ShellDriverClassLoadersTest`（10 项：默认版本优先于清单声明与更高版本、
  默认版本缺失回落、删默认版本清记录、按 `files` 解析 jar、老格式目录回落、未安装无 jar、自检能识别假 jar）、
  `ShellDriverDefaultsTest`（6 项：读写、只清指定驱动、损坏文件不影响可用性、历史文件名仍可读、空入参不 NPE、
  合并后的驱动线仍读得出旧标识的记录）、
  `ShellJdbcDriverDefaultsTest`（4 项：默认版本跟随记录、记录指向未装版本不算数、自动选择按默认 → 声明 → 已装最高回落、空类型/空列表不炸）、
  `ShellDriverItemTest`（10 项：JDBC 驱动级范围、协议未安装时按推荐版本报范围、要求版本只显示推荐的那一个、
  装了显示生效版本的范围、三列版本各说各事、JDBC 默认版本独立显示、清单逐版本声明范围、失效状态不按已安装/MISSING 归类且纳入一键升级修复）、
  `ShellDriverVersionItemTest`（6 项：未安装也列出声明版本、已安装非默认、默认标记、未声明版本不编范围、
  JDBC 版本行也能标默认、失效版本显示失效状态）、
  `ShellProtocolDriverRegistryTest`（22 项，含共享类库池整体删除、部分缺失、文件大小不符、元数据损坏均识别失效，
  以及同一驱动保留完好版本时不因另一条损坏记录整行失效）、`ShellDriverProviderPaneTest`（3 项：扩展协议面板只有「自动」、不写 JDBC 驱动选择、
  FXML 的 `protocol` 属性能被加载、缺驱动提示按安装状态显示，mosh 新增/编辑表单也能加载驱动面板）通过。
- 开发态实测（不带任何 IDE 配置，`mvn dependency:build-classpath -Dmdep.includeScope=runtime`
  拼出的运行类路径）：jedis / minio / smbj / okhttp / brotli / jSerialComm / sardine / commons-net /
  valkey 十个入口类全部可由 `AppClassLoader` 加载，`appendInstalled()` 返回 0（开发态不追加），
  `selfCheckInstalled()` 对真实 `redis-remote-7.1.0` 给出 `self-contained, jars=7`。
- 发行包实测：`BOOT-INF/lib` 在 LLM 外置后为 108 个（较裁剪前 125 个少 17 个），协议类库与纯协议传递依赖均不在包内；
  mosh 外置后当前实测为 90 个（fat JAR 体积见上文），`protobuf-java` 已不在包内。
- 驱动安装实测：用本地 Maven 仓库做 fetcher 逐个安装 12 个协议，入口类都能从「只含驱动 jar 的隔离类加载器」加载；
  mongodb 解析出 5 个 jar（sync/core/bson/record-codec/snappy），webdav 解析出 12 个（sardine + jaxb 链）。
- `base/base-pkg`：`LauncherClassLoaderTest`（2 项）现场编译一个探针 jar，证明追加前加载不到、
  追加后能从加载器里加载到，重复追加去重，父加载器的类不受影响。
