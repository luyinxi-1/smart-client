package com.upc.config.restTemplate;

import com.upc.common.utils.UserUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.http.client.ClientHttpRequestInterceptor;

import java.io.IOException;

@Component
public class RestTemplateRequestInterceptor implements ClientHttpRequestInterceptor {

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution) throws IOException {
        // 从环境变量中获取token
        String token = null;
        if (UserUtils.get() != null && UserUtils.get().getToken() != null)
            token = UserUtils.get().getToken();

        // 如果token存在，则添加到请求头
        if (ObjectUtils.isNotEmpty(token)) {
            request.getHeaders().add("token", token);
        }

        // 继续执行请求
        return execution.execute(request, body);
    }
}