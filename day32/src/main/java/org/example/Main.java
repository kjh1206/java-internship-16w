package org.example;

/**
 * 练 1：打印当前 JDK 版本
 * 练 2：用 Jackson 序列化（验证 compile 依赖真的可用）
 * 练 3：探测 provided 依赖在运行时是否可见
 *
 * 三种运行方式，结论不同，正好用来讲 scope：
 *   ① 裸 jar：       java -jar target/day32-1.0.0.jar
 *      → Jackson 缺失（thin jar 不带依赖）
 *   ② 带 lib 的 cp： java -cp "target/day32-1.0.0.jar;target/lib/*" org.example.Main
 *      → Jackson 可用，jakarta.servlet 仍然缺失（provided 被过滤）
 *   ③ Fat jar：     mvn -Pboot clean package 后 java -jar
 *      → BOOT-INF/lib 里只有 compile 依赖
 */
public class Main {

    public static  void main(String[] args) {
        System.out.println("java.version  = " + System.getProperty("java.version"));
        System.out.println("java.vendor   = " + System.getProperty("java.vendor"));
        System.out.println("java.home     = " + System.getProperty("java.home"));
        System.out.println("os.arch       = " + System.getProperty("os.arch"));
        System.out.println();

        // 练 2：Jackson（compile 依赖）
        try {
            com.fasterxml.jackson.databind.ObjectMapper mapper =
                    new com.fasterxml.jackson.databind.ObjectMapper();
            var data = java.util.Map.of("course", "day32", "topic", "Maven", "ok", true);
            String json = mapper.writeValueAsString(data);
            System.out.println("[compile 依赖] Jackson 可用，序列化结果 = " + json);
        } catch (Throwable e) {
            System.out.println("[compile 依赖] Jackson 不可用：" + e.getClass().getSimpleName()
                    + "（裸 jar 运行时正常现象，见运行方式②）");
        }

        // 练 3：provided 依赖（jakarta.servlet）
        try {
            Class.forName("jakarta.servlet.Servlet");
            System.out.println("[provided 依赖] jakarta.servlet 在 classpath 上");
        } catch (ClassNotFoundException e) {
            System.out.println("[provided 依赖] jakarta.servlet 不在 classpath 上"
                    + "（正常：provided 由 Tomcat 提供，Maven 不会打包它）");
        }

        // test 依赖：运行期永远看不到
        try {
            Class.forName("org.junit.jupiter.api.Test");
            System.out.println("[test 依赖] JUnit 意外可见");
        } catch (ClassNotFoundException e) {
            System.out.println("[test 依赖] JUnit 不可见（正常：test scope 不参与运行）");
        }

        System.out.println("\n[代码来源] " + Main.class.getProtectionDomain()
                .getCodeSource().getLocation().getPath());
    }
}
