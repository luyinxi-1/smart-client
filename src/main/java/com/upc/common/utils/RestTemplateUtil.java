package com.upc.common.utils;

import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.modular.client.controller.param.SyncInfoReceiveParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import javax.annotation.PostConstruct;
import java.io.*;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Component
public class RestTemplateUtil implements ApplicationContextAware {

    @Value("${baseurl}")
    private static String baseurl;

    // 静态字段来保存 baseurl
    private static String staticBaseUrl;

    // 通过构造器注入 RestTemplate
    private static RestTemplate restTemplate;

    // 创建 Logger 实例
    private static final Logger LOGGER = Logger.getLogger(RestTemplateUtil.class.getName());

    private static ApplicationContext context;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        RestTemplateUtil.context = applicationContext;
    }

    @Autowired
    public void setRestTemplate(RestTemplate restTemplate) {
        RestTemplateUtil.restTemplate = restTemplate;
    }

    @PostConstruct
    public void init() {
        RestTemplateUtil.staticBaseUrl = baseurl; // 将 baseurl 赋值给静态变量
    }

    /**
     * 发送 POST 请求并返回响应体
     *
     * @param url  请求的 URL
     * @param data 请求的数据（POST 请求体）
     * @param <T>  返回数据的类型
     * @return R<SyncInfoReceiveParam> 响应体内容
     */
    public static <T> R<SyncInfoReceiveParam> postForSync(String url, T data) {
        // 使用 RestTemplate 发送请求
        ResponseEntity<R<SyncInfoReceiveParam>> responseEntity = restTemplate.exchange(
                url, // 请求的 URL
                HttpMethod.POST, // HTTP 方法：POST
                new HttpEntity<>(data), // 请求体
                new ParameterizedTypeReference<R<SyncInfoReceiveParam>>() {
                } // 处理泛型类型
        );

        // 返回响应体
        return responseEntity.getBody();
    }

    /**
     * 发送 GET 请求并解析为泛型结果。
     * <p>
     * 使用 RestTemplate 发起 GET 请求，支持拼接查询参数，
     * 并自动将响应体解析为统一包装类 {@code R<T>}，然后提取其中的业务数据返回。
     * 若响应为空或返回码非 200，则抛出业务异常。
     *
     * @param url          请求地址（只传url路径）
     * @param uriVariables 查询参数键值对，将被追加到 URL 上
     * @param <T>          响应数据的类型
     * @return 响应包装对象 {@code R<T>} 中的业务数据部分
     * @throws BusinessException 当响应为空，或返回码不为 200 时抛出
     */

    public static <T> T getForObject(String url, Map<String, ?> uriVariables,
            ParameterizedTypeReference<R<T>> responseType) {

        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(url);
        if (uriVariables != null) {
            for (Map.Entry<String, ?> entry : uriVariables.entrySet()) {
                builder.queryParam(entry.getKey(), entry.getValue());
            }
        }

        ResponseEntity<R<T>> responseEntity = restTemplate.exchange(
                builder.toUriString(),
                HttpMethod.GET,
                HttpEntity.EMPTY,
                responseType // 处理泛型类型
        );

        R<T> result = responseEntity.getBody();
        if (result == null)
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "响应空");
        if (result.getCode() > 10000)
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "，服务器业务错误：" + result.getMessage());
        if (result.getCode() != 200) {
            LOGGER.log(Level.SEVERE, "响应错误：" + result.getMessage());
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR);
        }

        return result.getData();

    }

    public static <T> T getForObjectWithTimeout(
            String url,
            Map<String, ?> uriVariables,
            ParameterizedTypeReference<R<T>> responseType,
            int timeoutMillis) {

        // 1. 构造带超时的 RequestFactory
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMillis);
        factory.setReadTimeout(timeoutMillis);

        // 2. 基于这个 factory 创建一个临时 RestTemplate
        RestTemplate temp = new RestTemplate(factory);

        // 关键：沿用原来 restTemplate 的 UriTemplateHandler（里面一般配了 baseUrl）
        temp.setUriTemplateHandler(restTemplate.getUriTemplateHandler());
        // 如果你有自定义的消息转换器、拦截器，也一起拷过去
        temp.setMessageConverters(restTemplate.getMessageConverters());
        temp.setInterceptors(restTemplate.getInterceptors());

        // 3. 下面逻辑基本照抄原来的 getForObject
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(url);
        if (uriVariables != null) {
            for (Map.Entry<String, ?> entry : uriVariables.entrySet()) {
                builder.queryParam(entry.getKey(), entry.getValue());
            }
        }

        ResponseEntity<R<T>> responseEntity = temp.exchange(
                builder.toUriString(),
                HttpMethod.GET,
                HttpEntity.EMPTY,
                responseType);

        R<T> result = responseEntity.getBody();
        if (result == null)
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "响应空");
        if (result.getCode() > 10000)
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR,
                    "，服务器业务错误：" + result.getMessage());
        if (result.getCode() != 200) {
            LOGGER.log(Level.SEVERE, "响应错误：" + result.getMessage());
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR);
        }

        return result.getData();
    }

    /**
     * 发送 POST 请求并解析为泛型结果。
     * <p>
     * 使用 RestTemplate 发起 POST 请求，支持拼接查询参数，
     * 并自动将响应体解析为统一包装类 {@code R<T>}，然后提取其中的业务数据返回。
     * 若响应为空或返回码非 200，则抛出业务异常。
     *
     * @param url          请求地址（只传 url 路径）
     * @param uriVariables 查询参数键值对，将被追加到 URL 上
     * @param requestBody  POST 请求体内容
     * @param responseType 响应结果的泛型类型
     * @param <T>          响应数据的类型
     * @return 响应包装对象 {@code R<T>} 中的业务数据部分
     * @throws BusinessException 当响应为空，或返回码不为 200 时抛出
     */
    public static <T> T postForObject(String url,
            Map<String, ?> uriVariables,
            Object requestBody,
            ParameterizedTypeReference<R<T>> responseType) {

        // 拼接 URL + 查询参数
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(url);
        if (uriVariables != null) {
            for (Map.Entry<String, ?> entry : uriVariables.entrySet()) {
                builder.queryParam(entry.getKey(), entry.getValue());
            }
        }

        // 请求实体（body + header）
        HttpEntity<Object> requestEntity = new HttpEntity<>(requestBody);

        ResponseEntity<R<T>> responseEntity = restTemplate.exchange(
                builder.toUriString(),
                HttpMethod.POST,
                requestEntity,
                responseType);

        R<T> result = responseEntity.getBody();
        if (result == null) {
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "响应空");
        }
        if (result.getCode() > 10000) {
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, result.getMessage());
        }
        if (result.getCode() != 200) {
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR);
        }

        return result.getData();
    }

    /**
     * 1. POST 请求 - 主体为 JSON 对象 (这是你需要的新方法)
     * 用于发送像 List<Long> 或 DTO 这样的对象作为请求体。
     */
    public static <T> T postForObject(String url,
            Object requestBody, // 第二个参数是 Object
            ParameterizedTypeReference<R<T>> responseType) {

        // 设置请求头为 application/json
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        // 请求实体（body + header）
        HttpEntity<Object> requestEntity = new HttpEntity<>(requestBody, headers);

        ResponseEntity<R<T>> responseEntity = restTemplate.exchange(
                url, // 假设你有 BASE_URL
                HttpMethod.POST,
                requestEntity,
                responseType);

        // --- 以下是您提供的健壮的错误处理逻辑，非常好！---
        R<T> result = responseEntity.getBody();
        if (result == null) {
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "响应空");
        }
        if (result.getCode() > 10000) { // 假设这是业务错误码
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, result.getMessage());
        }
        if (result.getCode() != 200) { // 假设 200 是成功码
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "请求失败：" + result.getMessage());
        }

        return result.getData();
    }

    public static void downloadFiles(List<String> fileURLs) {
        // 创建一个线程池，用于并发执行下载任务
        ExecutorService executorService = Executors.newFixedThreadPool(5); // 5 个并发线程

        try {
            // 提交每个下载任务到线程池
            List<Callable<Void>> tasks = fileURLs.stream()
                    .map(url -> (Callable<Void>) () -> {
                        downloadFile(url);
                        return null; // 返回 null，因为我们不关心返回值
                    })
                    .collect(Collectors.toList());

            // 执行任务
            executorService.invokeAll(tasks);
        } catch (InterruptedException e) {
            LOGGER.log(Level.SEVERE, "下载任务被中断", e);
        } finally {
            executorService.shutdown(); // 关闭线程池
        }
    }

    public static void downloadFile(String fileURL) {
        if (RestTemplateUtil.staticBaseUrl == null) {
            String baseurl = context.getEnvironment().getProperty("baseurl");
            RestTemplateUtil.staticBaseUrl = baseurl;
        }
        if (fileURL.startsWith("upload/"))
            fileURL = RestTemplateUtil.staticBaseUrl + "/" + fileURL;
        else if (fileURL.startsWith("/upload/"))
            fileURL = RestTemplateUtil.staticBaseUrl + fileURL;
        String projectDir = System.getProperty("user.home"); // 获取当前项目的路径

        Path smartTextbookPath = Paths.get(projectDir, ".SmartTextbook");

        if (!Files.exists(smartTextbookPath)) {
            try {
                Files.createDirectories(smartTextbookPath);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        // 解析 URL 获取相对路径和保存路径
        URI uri = URI.create(fileURL);
        String encodedUrl = uri.toASCIIString();
        uri = URI.create(encodedUrl);

        String urlPath = uri.getPath();
        String relativePath = urlPath.substring(urlPath.indexOf("/") + 1); // 去掉最前面的 "/"
        Path savePath = Paths.get(projectDir, ".SmartTextbook", relativePath);

        // 创建保存目录（如果目录不存在）
        try {
            Files.createDirectories(savePath.getParent());
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "创建目录失败", e);
            return;
        }

        RestTemplate restTemplate = new RestTemplate();

        // 使用 execute 方法进行流式下载
        try {
            restTemplate.execute(uri, HttpMethod.GET, null, clientHttpResponse -> {
                if (clientHttpResponse.getStatusCode().is2xxSuccessful()) {
                    try (InputStream inputStream = clientHttpResponse.getBody();
                            BufferedOutputStream outputStream = new BufferedOutputStream(
                                    new FileOutputStream(savePath.toFile()))) {

                        byte[] buffer = new byte[8192];
                        int bytesRead;
                        while ((bytesRead = inputStream.read(buffer)) != -1) {
                            outputStream.write(buffer, 0, bytesRead);
                        }
                    } catch (IOException e) {
                        LOGGER.log(Level.SEVERE, "文件写入失败", e);
                        // 可以在这里抛出运行时异常以便外层捕获，或者根据业务需求处理
                    }
                } else {
                    LOGGER.severe("HTTP 请求失败，状态码: " + clientHttpResponse.getStatusCode());
                }
                return null;
            });
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().value() == 404) {
                LOGGER.severe("请求的文件未找到 (404)：" + e.getResponseBodyAsString());
            } else {
                LOGGER.log(Level.SEVERE, "发生客户端错误", e);
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "文件下载过程中发生异常", e);
        }
    }

}
