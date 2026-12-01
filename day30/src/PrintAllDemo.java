import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

/**
 * 练 2：printAll(Object) —— 用反射打印对象所有字段名和值，含父类
 *
 * 关键点：
 *  1. getDeclaredFields() 只返回"本类声明"的字段，不含继承的 —— 所以要沿父类链循环
 *  2. 到 Object 就停（Object 没有业务字段）
 *  3. static 字段不属于实例，应该单独标注或跳过
 *  4. setAccessible(true) 才能读 private；JDK 17+ 对 JDK 内部类会抛 InaccessibleObjectException（需 --add-opens）
 */
public class PrintAllDemo {

    // ===== 三层继承，用于验证"能不能打到父类" =====
    static class Animal {
        private String species = "未知物种";
        protected int legs = 4;
        public static String kingdom = "动物界";     // static：演示标注
    }

    static class Dog extends Animal {
        private String name = "旺财";
        private int age = 3;
        private double weight = 12.5;
    }

    static class GuideDog extends Dog {
        private String owner = "王五";
        private boolean working = true;
    }

    public static void printAll(Object obj) {
        if (obj == null) {
            System.out.println("null");
            return;
        }
        Class<?> c = obj.getClass();
        List<String> lines = new ArrayList<>();

        // 沿继承链向上走，直到 Object（不含）
        for (; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                f.setAccessible(true);
                String tag = Modifier.isStatic(f.getModifiers()) ? "[static] " : "";
                String value;
                try {
                    // static 字段用 null 作"实例"也能读
                    Object v = f.get(obj);
                    value = String.valueOf(v);
                } catch (IllegalAccessException e) {
                    value = "<无法访问>";
                }
                lines.add(String.format("%-14s %-16s = %s", tag + c.getSimpleName(), f.getName(), value));
            }
        }

        System.out.println("--- " + obj.getClass().getSimpleName() + " 共 " + lines.size() + " 个字段 ---");
        lines.forEach(System.out::println);
    }

    public static void main(String[] args) {
        printAll(new GuideDog());

        System.out.println();
        printAll(new Object());

        System.out.println();
        printAll(null);
    }
}
