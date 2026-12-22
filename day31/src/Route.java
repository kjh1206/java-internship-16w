import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 练 1/练 2：自定义路由注解
 *
 * 三个元注解必须写对，少一个就"扫不到"：
 *   @Retention(RUNTIME)  ← 最关键：默认是 CLASS，运行期反射读不到！
 *   @Target(METHOD)      ← 限定只能标在方法上
 *   （@Documented 可选，只是让 javadoc 显示）
 *
 * 注解本身不带逻辑，逻辑在"读取注解的人"（RouterDemo）里——
 * 这就是所有框架（Spring 的 @RequestMapping、JAX-RS 的 @Path）的最小原型。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Route {

    /** 路径，必填（没有默认值 = 用注解时必须写） */
    String value();

    /**
     * HTTP 方法，有默认值 → 可以只写 @Route("/x")
     * 注意注解里的"默认值"只能是编译期常量。
     */
    String method() default "GET";
}
