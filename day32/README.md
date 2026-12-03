# day32 · Maven 三练：打包、传递依赖、scope

> 环境：IDEA 自带 Maven（`E:\IntelliJ IDEA\IntelliJ IDEA 2025.3.3\plugins\maven\lib\maven3`），
> JDK 21.0.9（Microsoft Build）。命令行没有 `mvn`，用自带的那份即可。

## 项目结构

```
day32/
├── pom.xml
└── src
    ├── main/java/org/example/Main.java      # 打印 JDK、探测三类依赖
    └── test/java/org/example/MainTest.java  # 只在 mvn test 时编译执行
```

三个依赖刚好覆盖三种 scope：

| 依赖 | scope | 编译可见 | 运行可见 | 进 fat jar |
|---|---|---|---|---|
| Jackson (`jackson-databind`) | compile（默认） | ✅ | ✅ | ✅ |
| JUnit (`junit-jupiter`) | test | ✅（仅 test 目录） | ❌ | ❌ |
| Servlet API (`jakarta.servlet-api`) | provided | ✅ | 由容器提供 | 见练 3（有反转） |

## 练 1：打包并运行

```bash
mvn clean package            # 产物 target/day32-1.0.0.jar（4.2 KB）
java -jar target/day32-1.0.0.jar
```

输出：

```
java.version  = 21.0.9
java.vendor   = Microsoft
java.home     = C:\Program Files\Microsoft\jdk-21.0.9.10-hotspot
os.arch       = amd64

[compile 依赖] Jackson 不可用：NoClassDefFoundError（裸 jar 运行时正常现象）
[provided 依赖] jakarta.servlet 不在 classpath 上
[test 依赖] JUnit 不可见
```

**关键认知**：`mvn package` 出来的是 **thin jar**——只有你自己的 class，不含任何依赖。

```
$ jar tf target/day32-1.0.0.jar
META-INF/MANIFEST.MF
org/example/Main.class
META-INF/maven/org.example/day32/pom.xml
```

所以 `java -cp "target/*.jar"` 只能跑"不依赖第三方库"的代码。要带依赖跑有两条路：

```bash
# 路 A：把依赖复制出来，手工拼 classpath
mvn dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib-runtime
java -cp "target/day32-1.0.0.jar;target/lib-runtime/*" org.example.Main

# 路 B：打 fat jar（见练 3 的 boot profile）
```

## 练 2：依赖树与传递依赖

```bash
mvn dependency:tree
```

```
[INFO] +- com.fasterxml.jackson.core:jackson-databind:jar:2.17.2:compile
[INFO] |  +- com.fasterxml.jackson.core:jackson-annotations:jar:2.17.2:compile
[INFO] |  \- com.fasterxml.jackson.core:jackson-core:jar:2.17.2:compile
[INFO] +- org.junit.jupiter:junit-jupiter:jar:5.10.2:test
[INFO] |  +- org.junit.jupiter:junit-jupiter-api:jar:5.10.2:test
[INFO] |  |  +- org.junit.platform:junit-platform-commons:jar:1.10.2:test
[INFO] |  +- org.junit.jupiter:junit-jupiter-params:jar:5.10.2:test
[INFO] |  \- org.junit.jupiter:junit-jupiter-engine:jar:5.10.2:test
[INFO] |     \- org.junit.platform:junit-platform-engine:jar:1.10.2:test
[INFO] \- jakarta.servlet:jakarta.servlet-api:jar:6.0.0:provided
```

**答案**：我们只声明了 `jackson-databind`，但 `jackson-core`（和 `jackson-annotations`）是被它**传递引入**的——databind 内部有自己的编译时依赖，Maven 自动解析。

同理：声明 1 个 `junit-jupiter`，实际引入 **11 个 jar**（jupiter-api/params/engine + platform-commons/engine + opentest4j + apiguardian）。

实用技巧：

```bash
mvn dependency:tree -Dincludes=com.fasterxml.jackson.core:jackson-core   # 只查某依赖
mvn dependency:tree -Dverbose                                            # 显示冲突与被忽略的分支
```

## 练 3：scope 到底怎么影响打包（有反转）

### 3.1 thin jar：什么都不带

上面练 1 已经证明：`target/day32-1.0.0.jar` 里没有 `BOOT-INF/lib`，也没有任何依赖 jar。

### 3.2 `copy-dependencies` 的坑

```bash
mvn dependency:copy-dependencies -DoutputDirectory=target/lib
```

**默认会把 test 和 provided 也复制进来**（12 个 jar）：

```
apiguardian... junit-jupiter... opentest4j... jakarta.servlet-api-6.0.0.jar ...
```

这不是"打包"，只是"复制"。要模拟真实的运行时 classpath，必须加 `-DincludeScope=runtime`：

```bash
mvn dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib-runtime
# → 只剩 3 个：jackson-databind / jackson-annotations / jackson-core
```

此时运行：

```
[compile 依赖] Jackson 可用，序列化结果 = {"course":"day32","topic":"Maven","ok":true}
[provided 依赖] jakarta.servlet 不在 classpath 上   ← provided 被过滤
[test 依赖] JUnit 不可见                            ← test 被过滤
```

### 3.3 fat jar：BOOT-INF/lib 里到底有没有 provided？

开启 `boot` profile：

```bash
mvn -Pboot clean package
jar tf target/day32-1.0.0.jar | grep BOOT-INF/lib
```

结果（**和多数教程说的不一样**）：

```
BOOT-INF/lib/jackson-databind-2.17.2.jar
BOOT-INF/lib/jackson-annotations-2.17.2.jar
BOOT-INF/lib/jackson-core-2.17.2.jar
BOOT-INF/lib/jakarta.servlet-api-6.0.0.jar      ← provided 竟然在！
BOOT-INF/lib/spring-boot-jarmode-tools-3.3.2.jar
```

运行时也确认了：

```
[provided 依赖] jakarta.servlet 在 classpath 上
```

**正确结论**（容易背错的点）：

| 打包方式 | provided 依赖去向 |
|---|---|
| `maven-jar-plugin` 普通 jar | 根本不打依赖 |
| `copy-dependencies` | 默认复制；`includeScope=runtime` 时排除 |
| Spring Boot **jar** repackage | **打进 `BOOT-INF/lib`**（本练习实测） |
| Spring Boot **war** repackage | 打进 `WEB-INF/lib-provided`，与 `WEB-INF/lib` 分开 |

原因：`provided` 的语义是"运行期由宿主提供"。打成 **war** 时宿主是 Tomcat，所以单独放 `lib-provided` 且默认不加载；打成**可执行 jar** 时没有外部宿主，Spring Boot 就把 provided 一起打进去，避免运行时 NoClassDefFoundError。

所以"provided 一定不打包"是**错的**，必须看打包插件和包装类型。

## 四条命令速查

```bash
mvn clean package                 # 编译 + 测试 + 打 thin jar
mvn -DskipTests clean package     # 跳过测试
mvn dependency:tree               # 依赖树（查传递依赖/冲突）
mvn dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib-runtime
```

## 三个坑

1. **`java -cp target/*.jar` 跑不起来第三方库**：thin jar 不含依赖，需要 fat jar 或手工拼 classpath。
2. **`copy-dependencies` 默认带 test/provided**：要 `-DincludeScope=runtime` 才等价于运行期 classpath。
3. **provided ≠ 不打包**：Spring Boot 可执行 jar 会把它打进去，只有 war 才放 `lib-provided`。

## 验收

- [x] `mvn clean package` 产出可执行 thin jar，`java -jar` 能打印 JDK 21.0.9
- [x] 能说出 `jackson-core` 是 `jackson-databind` 的传递依赖
- [x] 能用 `-DincludeScope=runtime` 解释 provided/test 的过滤
- [x] 能解释 BOOT-INF/lib 里为什么会出现 provided 依赖
