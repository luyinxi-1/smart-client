package com.upc.config;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.servlet.*;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
@Component
@Order(0) // 或者用 @Order(Ordered.HIGHEST_PRECEDENCE)
public class SimpleCorsFilter implements Filter {

    @Override
    public void doFilter(ServletRequest req,
                         ServletResponse res,
                         FilterChain chain) throws IOException, ServletException {

        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String origin = request.getHeader("Origin");
        boolean isCors = (origin != null && origin.startsWith("http://localhost"));

        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            // 预检请求：直接设置 CORS 头 + 返回 200，不再往后转发
            if (isCors) {
                setCorsHeaders(request, response, origin);
            }
            response.setStatus(HttpServletResponse.SC_OK);
        } else {
            // 正常请求：先让业务/代理执行完，再用我们这层覆盖 CORS 头
            chain.doFilter(req, res);

            if (isCors) {
                setCorsHeaders(request, response, origin);
            }
        }
    }

    private void setCorsHeaders(HttpServletRequest request,
                                HttpServletResponse response,
                                String origin) {

        // 允许当前前端 origin
        response.setHeader("Access-Control-Allow-Origin", origin);
        response.setHeader("Vary", "Origin"); // 建议加上，避免缓存问题

        // 允许带 cookie
        response.setHeader("Access-Control-Allow-Credentials", "true");

        // 允许的方法
        response.setHeader("Access-Control-Allow-Methods",
                "GET,POST,PUT,DELETE,OPTIONS");

        // 允许的请求头
        String reqHeaders = request.getHeader("Access-Control-Request-Headers");
        String baseHeaders = "Origin, X-Requested-With, Content-Type, Accept, Authorization, token";

        if (reqHeaders != null && !reqHeaders.isEmpty()) {
            response.setHeader("Access-Control-Allow-Headers",
                    baseHeaders + ", " + reqHeaders);
        } else {
            response.setHeader("Access-Control-Allow-Headers", baseHeaders);
        }

        // 预检缓存时间
        response.setHeader("Access-Control-Max-Age", "3600");
    }
}



