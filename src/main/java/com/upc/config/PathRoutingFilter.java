package com.upc.config;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StreamUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UriComponentsBuilder;
import java.net.URI;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.Duration;
import java.util.*;

@Component
public class PathRoutingFilter extends OncePerRequestFilter {

    private final ProxyProperties props;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final RestTemplate restTemplate;


    private static final Set<String> HOP_BY_HOP = new HashSet<>(Arrays.asList(
            HttpHeaders.CONNECTION,
            "Keep-Alive",
            HttpHeaders.PROXY_AUTHENTICATE,
            HttpHeaders.PROXY_AUTHORIZATION,
            HttpHeaders.TE,
            HttpHeaders.TRAILER,
            HttpHeaders.TRANSFER_ENCODING,
            HttpHeaders.UPGRADE,
            HttpHeaders.HOST
    ));


    public PathRoutingFilter(ProxyProperties props, RestTemplateBuilder builder) {
        this.props = props;
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(30))
                .build();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // 永远本地处理的路径直接放行
        String path = request.getRequestURI();
        return matchesAny(path, props.getAlwaysLocal());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res,
                                    FilterChain chain)
            throws ServletException, IOException {

        String path = req.getRequestURI();

        // 处理 CORS 预检请求
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            res.setHeader("Access-Control-Allow-Origin", "*");
            res.setHeader("Access-Control-Allow-Methods", "*");
            res.setHeader("Access-Control-Allow-Headers", "*");
            res.setHeader("Access-Control-Max-Age", "3600");
            res.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        // 白名单路径 → 本服务处理
        if (matchesAny(path, props.getWhitelist())) {
            chain.doFilter(req, res);
            // 添加 CORS 头到本地处理的响应
            res.setHeader("Access-Control-Allow-Origin", "*");
            res.setHeader("Access-Control-Allow-Methods", "*");
            res.setHeader("Access-Control-Allow-Headers", "*");
            return;
        }

        // 其他路径 → 转发到上游
        if (props.getUpstream() == null || props.getUpstream().isEmpty()) {
            res.sendError(HttpStatus.BAD_GATEWAY.value(), "Upstream not configured");
            return;
        }

        // 关键：生成 URI（不要用 String URL），并声明 queryString 已经编码过
        URI targetUri = UriComponentsBuilder
                .fromHttpUrl(props.getUpstream())
                .path(path)
                .query(req.getQueryString())
                .build(true)   // query 已编码（浏览器/前端传来的 %E5%...），不要再编码
                .toUri();

        // 复制请求头
        HttpHeaders outboundHeaders = new HttpHeaders();
        Enumeration<String> headerNames = req.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            if (!HOP_BY_HOP.contains(name)) {
                outboundHeaders.put(name, Collections.list(req.getHeaders(name)));
            }
        }

        // 建议：代理不透传 Host / Content-Length（避免上游路由/长度校验问题）
        outboundHeaders.remove(HttpHeaders.HOST);
        outboundHeaders.remove(HttpHeaders.CONTENT_LENGTH);

        byte[] body = StreamUtils.copyToByteArray(req.getInputStream());

        HttpMethod method = HttpMethod.resolve(req.getMethod());
        if (method == null) {
            res.sendError(HttpStatus.METHOD_NOT_ALLOWED.value(), "Unsupported method: " + req.getMethod());
            return;
        }

        ResponseEntity<byte[]> upstreamResp;
        try {
            RequestEntity<byte[]> requestEntity = new RequestEntity<>(body, outboundHeaders, method, targetUri);
            upstreamResp = restTemplate.exchange(requestEntity, byte[].class);
        } catch (Exception ex) {
            res.sendError(HttpStatus.BAD_GATEWAY.value(),
                    "Upstream request failed: " + ex.getMessage());
            return;
        }

        // 复制响应头与状态
        res.setStatus(upstreamResp.getStatusCodeValue());
        upstreamResp.getHeaders().forEach((k, v) -> {
            if (!HOP_BY_HOP.contains(k)) {
                for (String value : v) {
                    res.addHeader(k, value);
                }
            }
        });

        // 添加 CORS 头到代理响应
        res.setHeader("Access-Control-Allow-Origin", "*");
        res.setHeader("Access-Control-Allow-Methods", "*");
        res.setHeader("Access-Control-Allow-Headers", "*");

        byte[] responseBody = upstreamResp.getBody();
        if (responseBody != null) {
            res.getOutputStream().write(responseBody);
        }
    }

/*    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res,
                                    FilterChain chain)
            throws ServletException, IOException {

        String path = req.getRequestURI();

        // 处理CORS预检请求
        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            res.setHeader("Access-Control-Allow-Origin", "*");
            res.setHeader("Access-Control-Allow-Methods", "*");
            res.setHeader("Access-Control-Allow-Headers", "*");
            res.setHeader("Access-Control-Max-Age", "3600");
            res.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        // 白名单路径 → 本服务处理
        if (matchesAny(path, props.getWhitelist())) {
            chain.doFilter(req, res);
            // 添加CORS头到本地处理的响应
            res.setHeader("Access-Control-Allow-Origin", "*");
            res.setHeader("Access-Control-Allow-Methods", "*");
            res.setHeader("Access-Control-Allow-Headers", "*");
            return;
        }

        // 其他路径 → 转发到上游
        if (props.getUpstream() == null || props.getUpstream().isEmpty()) {
            res.sendError(HttpStatus.BAD_GATEWAY.value(), "Upstream not configured");
            return;
        }

        String targetUrl = UriComponentsBuilder
                .fromHttpUrl(props.getUpstream())
                .path(path)
                .query(req.getQueryString())
                .build(true)
                .toUriString();

        // 复制请求头
        HttpHeaders outboundHeaders = new HttpHeaders();
        Enumeration<String> headerNames = req.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            if (!HOP_BY_HOP.contains(name)) {
                outboundHeaders.put(name, Collections.list(req.getHeaders(name)));
            }
        }

        byte[] body = StreamUtils.copyToByteArray(req.getInputStream());
        HttpMethod method = HttpMethod.resolve(req.getMethod());

        ResponseEntity<byte[]> upstreamResp;
        try {
            upstreamResp = restTemplate.exchange(
                    targetUrl, method,
                    new HttpEntity<>(body, outboundHeaders),
                    byte[].class
            );
        } catch (Exception ex) {
            res.sendError(HttpStatus.BAD_GATEWAY.value(),
                    "Upstream request failed: " + ex.getMessage());
            return;
        }

        // 复制响应头与状态
        res.setStatus(upstreamResp.getStatusCodeValue());
        upstreamResp.getHeaders().forEach((k, v) -> {
            if (!HOP_BY_HOP.contains(k)) {
                for (String value : v) res.addHeader(k, value);
            }
        });

        // 添加CORS头到代理响应
        res.setHeader("Access-Control-Allow-Origin", "*");
        res.setHeader("Access-Control-Allow-Methods", "*");
        res.setHeader("Access-Control-Allow-Headers", "*");

        byte[] responseBody = upstreamResp.getBody();
        if (responseBody != null) {
            res.getOutputStream().write(responseBody);
        }
    }*/

    private boolean matchesAny(String path, List<String> patterns) {
        if (patterns == null) return false;
        for (String p : patterns) {
            if (pathMatcher.match(p, path)) return true;
        }
        return false;
    }
}