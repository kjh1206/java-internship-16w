public class DefaultValue {
    static byte b;
    static short s;
    static int i;
    static long l;
    static float f;
    static double d;
    static char c;
    static boolean bool;

    public static void main(String[] args) {
        System.out.println("byte    = " + b);
        System.out.println("short   = " + s);
        System.out.println("int     = " + i);
        System.out.println("long    = " + l);
        System.out.println("float   = " + f);
        System.out.println("double  = " + d);
        System.out.println("char    = [" + c + "]");
        System.out.println("boolean = " + bool);

        System.out.println("---- char 的默认值其实是 0 字符 ----");
        System.out.println("(int) c = " + (int) c);
        System.out.println("c == '\\u0000' : " + (c == '\u0000'));
    }
}
