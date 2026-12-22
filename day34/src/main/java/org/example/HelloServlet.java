package org.example;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 第一个 Servlet：访问 /hello 返回 JSON。
 *
 * 关键点：
 * 1. 继承 HttpServlet，由容器（Tomcat）创建和管理
 * 2. @WebServlet("/hello") 是注解映射，等价于 web.xml 里配 url-pattern
 * 3. doGet / doPost 是 service() 按 method 分发后调用的
 */
@WebServlet("/hello")
public class HelloServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        // 中文必须指定 charset，否则 IE/旧浏览器乱码
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write("{\"status\":\"ok\",\"msg\":\"hello from tomcat 9\"}");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        doGet(req, resp);
    }
}
