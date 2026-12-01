import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

/**
 * 练 3：copy(Object src) —— 反射创建同类型新对象，把所有字段值复制过去（浅拷贝）
 *
 * 关键点：
 *  1. 用 src.getClass() 拿到"运行时类型"，newInstance 出的才是同一个类
 *  2. 字段要沿继承链复制，否则父类字段丢失
 *  3. 浅拷贝：基本类型复制值，引用类型复制"地址"（两个对象共享同一个数组/List）
 *  4. 前提：目标类要有可访问的无参构造器；没有的话要退回 getDeclaredConstructor(参数类型...)
 */
public class CopyDemo {

    static class Address {
        String city = "杭州";
        @Override public String toString() { return "Address(" + city + ")"; }
    }

    static class Base {
        protected int id = 100;      // protected 只是方便子类 toString 打印；父类字段必须一起拷贝
    }

    static class Student extends Base {
        private String name = "张三";
        private int age = 20;
        private int[] scores = {90, 85};       // 引用类型：浅拷贝后会共享
        private Address address = new Address();// 引用类型：同样共享

        @Override
        public String toString() {
            return "Student{id=" + id + ", name='" + name + "', age=" + age
                    + ", scores=" + java.util.Arrays.toString(scores) + ", address=" + address + "}";
        }
    }

    /** 浅拷贝：新对象 + 逐字段赋值 */
    @SuppressWarnings("unchecked")
    public static <T> T copy(T src) throws Exception {
        if (src == null) return null;
        Class<?> clazz = src.getClass();

        // ① 创建同类型新对象（要求无参构造器可访问）
        Constructor<?> ctor = clazz.getDeclaredConstructor();
        ctor.setAccessible(true);
        T dst = (T) ctor.newInstance();

        // ② 沿继承链把每个字段搬过去
        for (Class<?> c = clazz; c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                f.setAccessible(true);
                Object v = f.get(src);          // 浅：这里拿的是引用，不是副本
                f.set(dst, v);
            }
        }
        return dst;
    }

    public static void main(String[] args) throws Exception {
        Student src = new Student();
        Student dst = copy(src);

        System.out.println("src = " + src);
        System.out.println("dst = " + dst);
        System.out.println("是同一个对象吗 : " + (src == dst));
        System.out.println("scores 是同一个数组吗 : " + (src.scores == dst.scores));
        System.out.println("address 是同一个对象吗: " + (src.address == dst.address));

        // ③ 证明"浅"：改 dst 的数组/引用对象，src 跟着变
        dst.scores[0] = 0;
        dst.address.city = "上海";
        System.out.println("\n改 dst 之后——");
        System.out.println("src = " + src + "   ← scores 被改了");
        System.out.println("src.address.city = " + src.address.city);

        // ④ 证明基本类型是独立副本
        dst.age = 99;
        System.out.println("src.age = " + src.age + "（不受影响，基本类型是值拷贝）");

        // ⑤ 深拷贝怎么做：对引用字段递归 copy 或序列化（这里是裸的浅拷贝，故意不做）
        System.out.println("\n[说明] 若需要深拷贝：对每个引用字段递归 copy()，或用序列化/JSON 往返。");
    }
}
