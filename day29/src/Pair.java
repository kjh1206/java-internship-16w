/**
 * 练 1：泛型类 Pair<A, B>
 *
 * 考点：
 *  1. 类级类型参数 <A, B> —— 两个独立的类型，互不约束
 *  2. swap() 的返回值是 {@code Pair<B, A>}，注意类型参数的位置交换了（不是 Pair<A,B>）
 *  3. 为什么 swap 不能"原地"改？因为 A 和 B 可能是不同类型，编译期就无法把 left 赋给 right
 *
 * @param <A> 左值类型
 * @param <B> 右值类型
 */
public class Pair<A, B> {

    private final A left;      // final：Pair 设计成不可变对象，swap 返回新对象而不是改自己
    private final B right;

    public Pair(A left, B right) {
        this.left = left;
        this.right = right;
    }

    /** 静态工厂：类型推导比 new 更简洁 —— Pair.of("x", 1) 自动推断出 Pair<String,Integer> */
    public static <A, B> Pair<A, B> of(A left, B right) {
        return new Pair<>(left, right);
    }

    public A getLeft() {
        return left;
    }

    public B getRight() {
        return right;
    }

    /**
     * 交换左右，返回一个新 Pair。
     * 注意返回类型是 Pair<B, A>：左边变成了原来右边的类型 B，右边是 A。
     */
    public Pair<B, A> swap() {
        return new Pair<>(right, left);
    }

    @Override
    public String toString() {
        return "(" + left + ", " + right + ")";
    }

    public static void main(String[] args) {
        Pair<String, Integer> p = Pair.of("age", 18);
        System.out.println("原 Pair          : " + p + "  类型 = Pair<String,Integer>");

        Pair<Integer, String> s = p.swap();
        System.out.println("swap 之后        : " + s + "  类型 = Pair<Integer,String>");
        System.out.println("getLeft() 是 Integer : " + (s.getLeft() instanceof Integer));
        System.out.println("getRight() 是 String : " + (s.getRight() instanceof String));

        // 如果 swap 返回的仍是 Pair<String,Integer>，下面这行就通不过编译
        // 而现在 s.getLeft() 的类型是 Integer，所以可以当数字用
        int n = s.getLeft() + 1;
        System.out.println("s.getLeft() + 1   : " + n);

        // 同一个值两边类型相同也合法（A、B 只是名字，不要求不同）
        Pair<Integer, Integer> same = Pair.of(1, 2);
        System.out.println("同类型 Pair       : " + same.swap());
    }
}
