package com.upc.common;

import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.modular.client.service.IServerStatusService;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;

import static com.upc.common.utils.FileManageUtil.transferFile;
import static com.upc.common.utils.RestTemplateUtil.downloadFile;

import org.apache.catalina.connector.ClientAbortException;
import org.springframework.web.client.RequestCallback;
import org.springframework.web.client.ResponseExtractor;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Api(tags = "获取upload文件")
@RestController
public class GetUpload {

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private ExecutorService downloadExecutor; // 用于后台预下载，后面示例会用到

    @Autowired
    private IServerStatusService serverStatusService;

    @GetMapping("/upload/**")
    public void getUpload(HttpServletRequest request, HttpServletResponse response) {

        boolean online = serverStatusService.isServerOnline();

        // 获取原始请求 URI
        String requestUri = request.getRequestURI();
        try {
            requestUri = java.net.URLDecoder.decode(requestUri, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            e.printStackTrace();
        }
        String fileName = Paths.get(requestUri).getFileName().toString();

        // 拼接完整本地文件路径：projectDir + requestUri
        String projectDir = System.getProperty("user.home");
        Path smartTextbookPath = Paths.get(projectDir, ".SmartTextbook");

        if (!Files.exists(smartTextbookPath)) {
            try {
                Files.createDirectories(smartTextbookPath);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        Path filePath = Paths.get(projectDir, ".SmartTextbook", requestUri);

        boolean fileExists = Files.exists(filePath) && Files.isRegularFile(filePath);

        try {
            if (fileExists) {
                handleLocalWithRange(filePath, request, response);
            } else {
                if (!online)
                    throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "，无网络，文件访问失败，请稍后再试");

                // 当前请求走远程代理（支持 Range）
                proxyRemoteOnce(requestUri, request, response);

                // 后台再起一个完整下载任务做缓存
                asyncPreDownloadFullFile(requestUri, filePath);
            }
        } catch (BusinessException e) {
            // 这里你如果已经开始写流，就不要再往外抛给全局异常，避免 HttpMessageNotWritableException
            throw e;
        } catch (Exception e) {
            log.error("处理上传资源异常，uri={}", requestUri, e);
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "，文件访问失败，请稍后再试");
        }

//        if (!Files.exists(filePath)) {
//            // 文件不存在，下载文件
//            if (!online) {
//                throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "无网络，文件访问失败，请稍后再试");
//            }
//            // 下载文件
//            downloadFile(requestUri);
//        }
//
//        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
//            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "文件访问失败，请稍后再试");
//        }
//
//        try {
//            // 先设置通用头：Content-Type / Content-Disposition，但“长度”先别设死
//            setupBasicHeaders(response, filePath, fileName);
//
//            String rangeHeader = request.getHeader("Range");
//            if (rangeHeader != null) {
//                // 有 Range：走部分内容返回
//                transferFileWithRange(filePath, rangeHeader, response);
//            } else {
//                // 没 Range：走完整文件
//                transferFileFull(filePath, response);
//            }
//        } catch (Exception e) {
//            e.printStackTrace();
//            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "文件访问失败，请稍后再试");
//        }

//        if (Files.exists(filePath) && Files.isRegularFile(filePath)) {
//            try {
//                this.setupResponseHeaders(response, filePath, fileName);
//                transferFile(filePath, response);
//            } catch (Exception e) {
//                e.printStackTrace();
//                throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "文件访问失败，请稍后再试");
//            }
//            return;
//        }
//        else {
//            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "文件访问失败，请稍后再试");
//        }
    }

    private void handleLocalWithRange(Path filePath, HttpServletRequest request, HttpServletResponse response) {

        // 通过 filePath 获取 fileName
        String fileName = filePath.getFileName().toString();
        try {
            // 先设置通用头：Content-Type / Content-Disposition，但“长度”先别设死
            setupBasicHeaders(response, filePath, fileName);

            String rangeHeader = request.getHeader("Range");
            if (rangeHeader != null) {
                // 有 Range：走部分内容返回
                transferFileWithRange(filePath, rangeHeader, response);
            } else {
                // 没 Range：走完整文件
                transferFileFull(filePath, response);
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "文件访问失败，请稍后再试");
        }
    }

    private void proxyRemoteOnce(String requestUri,
                                 HttpServletRequest request,
                                 HttpServletResponse response) {

        // 这里 VERY IMPORTANT：
        // 传相对路径 /upload/... 让 rootUri 生效
        String remotePath = requestUri; // 例如 "/upload/teaching_materials/audio/20251206/xxx.mp3"

        HttpHeaders headers = new HttpHeaders();
        String rangeHeader = request.getHeader("Range");
        if (rangeHeader != null) {
            headers.set("Range", rangeHeader);
        }

        RequestCallback requestCallback = remoteReq -> {
            // 先让你的 RestTemplateRequestInterceptor 生效，它会自动加自己的头
            remoteReq.getHeaders().putAll(headers); // 再覆盖/增加 Range
        };

        ResponseExtractor<Void> responseExtractor = remoteResp -> {
            // 状态码（200 / 206 / 404 ...）
            response.setStatus(remoteResp.getRawStatusCode());

            // 拷贝关键响应头给前端
            remoteResp.getHeaders().forEach((key, values) -> {
                if ("Transfer-Encoding".equalsIgnoreCase(key)) {
                    return;
                }
                for (String v : values) {
                    response.addHeader(key, v);
                }
            });

            // Body 流直接转发给前端
            try (InputStream in = remoteResp.getBody();
                 OutputStream out = response.getOutputStream()) {

                byte[] buffer = new byte[8 * 1024];
                int len;
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
                out.flush();
            } catch (IOException e) {
                // 这里注意：可能是 ClientAbortException，不要再抛 BusinessException
                log.warn("代理远程到前端时 IO 异常: {}", e.getMessage());
            }
            return null;
        };

        restTemplate.execute(remotePath, HttpMethod.GET, requestCallback, responseExtractor);
    }

    private void asyncPreDownloadFullFile(String requestUri, Path localFile) {
        downloadExecutor.submit(() -> {
            try {
                if (Files.exists(localFile) && Files.isRegularFile(localFile)) {
                    return;
                }
                Path parent = localFile.getParent();
                if (parent != null && !Files.exists(parent)) {
                    Files.createDirectories(parent);
                }

                Path tmp = localFile.resolveSibling(localFile.getFileName() + ".downloading");

                String remotePath = requestUri; // 仍然是相对路径 "/upload/..."

                restTemplate.execute(remotePath, HttpMethod.GET, null, remoteResp -> {
                    // 可以判断 status，如果是 404 就不要写文件了
                    int status = remoteResp.getRawStatusCode();
                    if (status >= 400) {
                        log.warn("预下载失败，远程状态码={}, uri={}", status, remotePath);
                        return null;
                    }

                    try (InputStream in = remoteResp.getBody();
                         OutputStream out = Files.newOutputStream(tmp)) {

                        byte[] buf = new byte[8 * 1024];
                        int len;
                        while ((len = in.read(buf)) != -1) {
                            out.write(buf, 0, len);
                        }
                        out.flush();
                    }
                    return null;
                });

                Files.move(tmp, localFile,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);

                log.info("预下载完成并缓存本地: {}", localFile);
            } catch (Exception e) {
                log.warn("预下载缓存失败 uri={}, path={}, msg={}",
                        requestUri, localFile, e.getMessage());
            }
        });
    }


    private void setupBasicHeaders(HttpServletResponse response, Path filePath, String fileName) {

//        log.info("File path: {}", filePath);
//        log.info("File name: {}", fileName);

        try {
            String mimeType = Files.probeContentType(filePath);
            if (mimeType == null) {
                mimeType = "application/octet-stream";
            }
            response.setContentType(mimeType);
        } catch (Exception e) {
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "获取文件类型失败");
        }

        response.setCharacterEncoding("UTF-8");

        try {
            String encodedFileName = URLEncoder.encode(fileName, "UTF-8").replaceAll("\\+", "%20");
            String contentDisposition = "inline;filename=\"" + fileName + "\"; filename*=UTF-8''" + encodedFileName;
            response.setHeader("Content-Disposition", contentDisposition);
        } catch (UnsupportedEncodingException e) {
            response.setHeader("Content-Disposition", "inline; filename=\"download.file\"");
        }

        // 这里先不设置 Content-Length，由后面的 full / range 分支自己设
    }


    public static void transferFileFull(Path filePath, HttpServletResponse response) {
        try {
            long fileLength = Files.size(filePath);
            response.setStatus(HttpServletResponse.SC_OK);
            response.setHeader("Accept-Ranges", "bytes");
            response.setContentLengthLong(fileLength);
        } catch (IOException e) {
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "获取文件大小失败");
        }

        doTransfer(filePath, 0, -1, response);
    }


    public static void transferFileWithRange(Path filePath, String rangeHeader, HttpServletResponse response) {
        try {
            long fileLength = Files.size(filePath);

            // Range: bytes=start-end
            // 例如：bytes=1000- 或 bytes=1000-2000
            String rangeValue = rangeHeader.replace("bytes=", "").trim();
            long start = 0;
            long end = fileLength - 1;

            if (rangeValue.startsWith("-")) {
                // 形如 "bytes=-500" 取最后 500 字节（这里可以简单不支持，看需求）
                long suffixLength = Long.parseLong(rangeValue.substring(1));
                if (suffixLength < fileLength) {
                    start = fileLength - suffixLength;
                }
            } else {
                String[] parts = rangeValue.split("-");
                start = Long.parseLong(parts[0]);
                if (parts.length > 1 && !parts[1].isEmpty()) {
                    end = Long.parseLong(parts[1]);
                }
            }

            if (start < 0 || end < start || start >= fileLength) {
                // 不合法的 Range，直接按全文件处理
                transferFileFull(filePath, response);
                return;
            }

            long contentLength = end - start + 1;

            response.setStatus(HttpServletResponse.SC_PARTIAL_CONTENT); // 206
            response.setHeader("Accept-Ranges", "bytes");
            response.setHeader("Content-Range",
                    String.format("bytes %d-%d/%d", start, end, fileLength));
            response.setContentLengthLong(contentLength);

            doTransfer(filePath, start, contentLength, response);

        } catch (IOException e) {
            e.printStackTrace();
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "文件传输失败");
        }
    }

    private static boolean isClientAbort(IOException e) {
        if (e instanceof ClientAbortException) {
            return true;
        }
        Throwable cause = e.getCause();
        while (cause != null) {
            if (cause instanceof ClientAbortException) {
                return true;
            }
            cause = cause.getCause();
        }
        // 防御性再加一层：有些容器类名不同，但 message 类似，也可以根据 className 判断
        String name = e.getClass().getName();
        return name.contains("ClientAbortException");
    }

    private static void doTransfer(Path filePath, long start, long length, HttpServletResponse response) {
        try (InputStream in = Files.newInputStream(filePath);
             BufferedInputStream bis = new BufferedInputStream(in);
             OutputStream out = response.getOutputStream();
             BufferedOutputStream bos = new BufferedOutputStream(out)) {

            // 跳过 start 之前的字节
            if (start > 0) {
                long skipped = 0;
                while (skipped < start) {
                    long s = bis.skip(start - skipped);
                    if (s <= 0) break;
                    skipped += s;
                }
            }

            byte[] buffer = new byte[8 * 1024];
            long remaining = (length < 0) ? Long.MAX_VALUE : length;

            while (remaining > 0) {
                int toRead = (int) Math.min(buffer.length, remaining);
                int bytesRead = bis.read(buffer, 0, toRead);
                if (bytesRead == -1) {
                    break;
                }
                bos.write(buffer, 0, bytesRead);
                remaining -= bytesRead;
            }
            bos.flush();
        } catch (IOException e) {
            // 1. 如果是客户端中断，记录一下就返回，不要再往外抛业务异常
            if (isClientAbort(e)) {
                log.warn("客户端中断了文件传输：{}，msg={}", filePath, e.getMessage());
                return; // 直接结束，不抛异常
            }

            // 2. 其他 IO 异常才算“真失败”
            log.error("文件传输失败：{}", filePath, e);
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "文件传输失败");
        }
    }

}
