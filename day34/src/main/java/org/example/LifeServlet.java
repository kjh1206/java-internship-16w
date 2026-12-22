package org.example;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 用成员变量计数器验证「Servlet 单实例、多线程」。
 *
 * 访问 /life 每次 count++，返回当前 count。
 * Tomcat 只创建这一个对象，1000 个请求线程共享 count
 * → count++ 的「读-改-写」被打断 → 最终值 < 请求数。
 */
@WebServlet("/life")
public class LifeServlet extends HttpServlet {

    /**
     * 阶段一（线程不安全）：private int count = 0;  count++ 会丢数（实测 1200 请求丢 36）
     * 阶段二（修好）：换成 AtomicInteger，CAS 保证原子性，计数精确
     */
    private final java.util.concurrent.atomic.AtomicInteger count =
            new java.util.concurrent.atomic.AtomicInteger(0);

    @Override
    public void init() {
        System.out.println("[init] 只调用一次, thread=" + Thread.currentThread().getName()
                + ", instance=" + System.identityHashCode(this));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        int now = count.incrementAndGet();   // 原子自增，不会丢
        resp.setContentType("text/plain;charset=UTF-8");
        resp.getWriter().write("count=" + now
                + ", thread=" + Thread.currentThread().getName()
                + ", instance=" + System.identityHashCode(this));
    }

    @Override
    public void destroy() {
        System.out.println("[destroy] 容器关闭时调用一次, 最终 count=" + count);
    }
}
