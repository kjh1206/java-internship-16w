import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 练 1 + 练 2：扫描 @Route、打印路由表、并按 path + method 分发调用
 *
 * 这就是 Spring MVC 的 DispatcherServlet 的极简版：
 *   启动时扫一遍控制器 → 建立 Map<"METHOD 路径", Method> → 请求来了查表 → 反射调用
 * 区别只是 Spring 用 ASM/字节码扫描整个包，我们这里只扫一个对象的方法。
 */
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
@interface Route {

    /** 路径，必填（没有默认值 = 用注解时必须写） */
    String value();

    /**
     * HTTP 方法，有默认值 → 可以只写 @Route("/x")
     * 注意注解里的"默认值"只能是编译期常量。
     */
    String method() default "GET";
}

public class RouterDemo {

    /** 一个"控制器"：方法上标路由，方法本身只是普通方法 */
    static class UserController {
        @Route("/users")                                   // method 用默认值 GET
        public String list() {
            return "[张三, 李四]";
        }

        @Route(value = "/users", method = "POST")
        public String create() {
            return "created id=3";
        }

        @Route("/users/count")
        public String count() {
            return "2";
        }

        // 没有 @Route，不应被扫到
        public String internal() {
            return "不该出现在路由表里";
        }
    }

    /** 启动时扫出来的路由表：key = "GET /users"，value = 对应的 Method */
    private static final Map<String, Method> ROUTES = new LinkedHashMap<>();

    public static void scan(Object controller) {
        Class<?> c = controller.getClass();
        for (Method m : c.getDeclaredMethods()) {
            Route r = m.getAnnotation(Route.class);     // 拿不到注解就返回 null
            if (r == null) continue;
            String key = r.method().toUpperCase() + " " + r.value();
            m.setAccessible(true);
            ROUTES.put(key, m);
        }
    }

    /** 练 1 的要求：路径 → 方法名 */
    public static void printRoutes() {
        System.out.println("--- 路由表 ---");
        for (Map.Entry<String, Method> e : ROUTES.entrySet()) {
            System.out.println(e.getKey() + "  →  " + e.getValue().getName() + "()");
        }
    }

    /** 练 2：按 path + method 分发，找不到就返回 404 文案 */
    public static String dispatch(String path, String method, Object controller) {
        String key = method.toUpperCase() + " " + path;
        Method m = ROUTES.get(key);
        if (m == null) {
            return "404 Not Found: " + method + " " + path;
        }
        try {
            return (String) m.invoke(controller);
        } catch (Exception e) {
            return "500 " + e.getCause();
        }
    }

    public static void main(String[] args) {
        UserController ctrl = new UserController();
        scan(ctrl);
        printRoutes();

        System.out.println("\n--- dispatch ---");
        System.out.println("GET  /users       → " + dispatch("/users", "GET", ctrl));
        System.out.println("POST /users       → " + dispatch("/users", "POST", ctrl));
        System.out.println("GET  /users/count → " + dispatch("/users/count", "GET", ctrl));
        System.out.println("POST /users/count → " + dispatch("/users/count", "POST", ctrl));   // 404
        System.out.println("GET  /nope        → " + dispatch("/nope", "GET", ctrl));            // 404

        System.out.println("\n[要点] 同一个路径 /users 因 method 不同映射到两个方法，");
        System.out.println("       key 必须带上 method，否则后者会覆盖前者（LinkedHashMap.put 覆盖）。");
    }
}
