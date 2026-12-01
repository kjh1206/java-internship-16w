import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 练 1：反射操作私有成员
 *
 * 场景：Person 的构造器、字段、方法全是 private，正常代码完全碰不到。
 * 反射三步曲：
 *   ① 拿 Class 对象
 *   ② getDeclaredXxx() 拿到成员（Declared = 本类声明的，含 private；不含继承来的）
 *   ③ setAccessible(true) 关掉访问检查，然后 newInstance / set / invoke
 */
public class ReflectPerson {

    // ===== 被反射的目标类 =====
    static class Person {
        private String name;
        private int age;

        private Person(String name, int age) {
            this.name = name;
            this.age = age;
        }

        private int secret(int n) {
            return n * 2 + age;
        }

        @Override
        public String toString() {
            return "Person{name='" + name + "', age=" + age + "}";
        }
    }

    public static void main(String[] args) throws Exception {
        Class<?> clazz = Class.forName("ReflectPerson$Person");   // 内部类名带 $ 前缀

        // ① 私有构造器创建对象
        Constructor<?> ctor = clazz.getDeclaredConstructor(String.class, int.class);
        ctor.setAccessible(true);                                  // ← 没有这行会抛 IllegalAccessException
        Object p = ctor.newInstance("张三", 18);
        System.out.println("① 反射创建 : " + p);

        // ② 改 private 字段 name
        Field nameField = clazz.getDeclaredField("name");
        nameField.setAccessible(true);
        Object old = nameField.get(p);
        nameField.set(p, "李四");
        System.out.println("② 字段 name: " + old + " -> " + nameField.get(p));
        System.out.println("   改完后对象: " + p);

        // ③ 调 private 方法 secret(int)
        Method secret = clazz.getDeclaredMethod("secret", int.class);
        secret.setAccessible(true);
        Object ret = secret.invoke(p, 10);                         // 10*2 + 18 = 38
        System.out.println("③ secret(10) 返回值 = " + ret + "（期望 38，类型 " + ret.getClass().getSimpleName() + "）");

        // 反向验证：不开 setAccessible 会怎样
        Method noAccess = clazz.getDeclaredMethod("secret", int.class);
        try {
            noAccess.invoke(p, 1);
        } catch (IllegalAccessException e) {
            System.out.println("④ 不 setAccessible 直接 invoke -> " + e.getClass().getName());
        }
    }
}
