package org.example;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 练 2 的副产品：test scope 依赖只在测试里能用。
 * 运行 mvn test 才会执行它；打包后的 jar 里没有 JUnit。
 */
class MainTest {

    @Test
    void jacksonSerializesMap() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        String json = mapper.writeValueAsString(java.util.Map.of("a", 1));
        assertEquals("{\"a\":1}", json);
    }

    @Test
    void jdkVersionLooksLike21() {
        String v = System.getProperty("java.version");
        assertTrue(v.startsWith("21"), "当前 JDK: " + v);
    }
}
