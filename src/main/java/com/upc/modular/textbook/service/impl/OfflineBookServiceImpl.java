package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.utils.UserUtils;
import com.upc.modular.textbook.entity.OfflineBook;
import com.upc.modular.textbook.mapper.OfflineBookMapper;
import com.upc.modular.textbook.service.IOfflineBookService;
import lombok.extern.slf4j.Slf4j;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.exception.ZipException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 离线教材包 服务实现类
 */
@Slf4j
@Service
public class OfflineBookServiceImpl extends ServiceImpl<OfflineBookMapper, OfflineBook>
        implements IOfflineBookService {

    @Value("${server.port:8080}")
    private String serverPort;

    // 用户目录（如 C:/Users/star）
    private static final String USER_HOME = System.getProperty("user.home");
    // 离线教材存储基础路径：用户目录/.SmartTextbook/upload/offline-books/
    private static final String OFFLINE_BOOKS_BASE_PATH = USER_HOME + "/.SmartTextbook/upload/offline-books/";
    // 相对路径前缀（用于URL访问）
    private static final String OFFLINE_BOOKS_URL_PREFIX = "upload/offline-books/";

    @Override
    public OfflineBook importOfflineBook(MultipartFile file, String password) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "请选择要导入的ZIP文件");
        }

        Long userId = UserUtils.get().getId();
        if (userId == null) {
            throw new BusinessException(BusinessErrorEnum.PLEASE_LOGIN, "用户未登录");
        }

        // 生成唯一目录名
        long timestamp = System.currentTimeMillis();
        String bookDirName = String.valueOf(timestamp);

        // 构建存储路径：~/.SmartTextbook/upload/offline-books/{userId}/{timestamp}/
        Path bookDir = Paths.get(OFFLINE_BOOKS_BASE_PATH, String.valueOf(userId), bookDirName);

        try {
            // 创建目录
            Files.createDirectories(bookDir);

            // 保存上传的ZIP文件到临时位置
            Path tempZipFile = bookDir.resolve("temp_" + file.getOriginalFilename());
            Files.copy(file.getInputStream(), tempZipFile, StandardCopyOption.REPLACE_EXISTING);

            // 解压ZIP文件
            try (ZipFile zipFile = new ZipFile(tempZipFile.toFile())) {
                if (zipFile.isEncrypted()) {
                    if (password == null || password.isEmpty()) {
                        throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "该ZIP包需要密码，请提供解压密码");
                    }
                    zipFile.setPassword(password.toCharArray());
                }
                zipFile.extractAll(bookDir.toString());
            }

            // 删除临时ZIP文件
            Files.deleteIfExists(tempZipFile);

            // 解析bookData.js获取教材信息
            OfflineBook offlineBook = parseBookInfo(bookDir);
            offlineBook.setUserId(userId);
            offlineBook.setImportPath(bookDir.toString());
            offlineBook.setImportTime(LocalDateTime.now());
            offlineBook.setIsDelete(0);

            // 构建index.html的访问URL（通过静态资源映射访问）
            String indexUrl = "http://127.0.0.1:" + serverPort + "/" + OFFLINE_BOOKS_URL_PREFIX
                    + userId + "/" + bookDirName + "/index.html";
            offlineBook.setIndexUrl(indexUrl);

            // 处理封面图片URL
            if (offlineBook.getCoverImage() != null && !offlineBook.getCoverImage().isEmpty()) {
                String coverUrl = "http://127.0.0.1:" + serverPort + "/" + OFFLINE_BOOKS_URL_PREFIX
                        + userId + "/" + bookDirName + "/" + offlineBook.getCoverImage();
                offlineBook.setCoverImage(coverUrl);
            }

            // 保存到数据库
            this.save(offlineBook);

            //log.info("成功导入离线教材: {}, 路径: {}", offlineBook.getBookName(), bookDir);
            return offlineBook;

        } catch (ZipException e) {
            // 解压失败，清理目录
            deleteDirectoryRecursively(bookDir);
            //log.error("解压ZIP文件失败: {}", e.getMessage());
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "解压失败，请检查密码是否正确");
        } catch (IOException e) {
            // IO异常，清理目录
            deleteDirectoryRecursively(bookDir);
            //log.error("导入离线教材失败: {}", e.getMessage());
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "导入失败: " + e.getMessage());
        }
    }

    @Override
    public List<OfflineBook> listByCurrentUser() {
        Long userId = UserUtils.get().getId();
        if (userId == null) {
            throw new BusinessException(BusinessErrorEnum.PLEASE_LOGIN, "用户未登录");
        }

        LambdaQueryWrapper<OfflineBook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(OfflineBook::getUserId, userId)
                .orderByDesc(OfflineBook::getImportTime);

        return this.list(queryWrapper);
    }

    @Override
    public OfflineBook getOfflineBookById(Long id) {
        if (id == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "ID不能为空");
        }

        OfflineBook offlineBook = this.getById(id);

        if (offlineBook == null) {
            throw new BusinessException(BusinessErrorEnum.NO_EXIT, "离线教材不存在");
        }

        return offlineBook;
    }

    @Override
    public void deleteOfflineBook(Long id) {
        OfflineBook offlineBook = getOfflineBookById(id);

        // 删除文件目录（物理删除）
        Path bookDir = Paths.get(offlineBook.getImportPath());
        deleteDirectoryRecursively(bookDir);

        // 从数据库物理删除
        this.removeById(id);

        //log.info("已删除离线教材: {}, 路径: {}", offlineBook.getBookName(), offlineBook.getImportPath());
    }

    @Override
    public OfflineBook importPublicOfflineBook(MultipartFile file, String password) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "请选择要导入的ZIP文件");
        }

        // 计算文件特征（使用文件名+大小作为简单判重）
        String fileName = file.getOriginalFilename();

        // 检查是否已导入过（通过文件名和大小判断）
        LambdaQueryWrapper<OfflineBook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(OfflineBook::getUserId, 0L); // 公共教材userId=0
        List<OfflineBook> existingBooks = this.list(queryWrapper);

        // 生成唯一目录名
        long timestamp = System.currentTimeMillis();
        String bookDirName = String.valueOf(timestamp);

        // 构建存储路径：~/.SmartTextbook/upload/offline-books/public/{timestamp}/
        Path bookDir = Paths.get(OFFLINE_BOOKS_BASE_PATH, "public", bookDirName);

        try {
            // 创建目录
            Files.createDirectories(bookDir);

            // 保存上传的ZIP文件到临时位置
            Path tempZipFile = bookDir.resolve("temp_" + file.getOriginalFilename());
            Files.copy(file.getInputStream(), tempZipFile, StandardCopyOption.REPLACE_EXISTING);

            // 解压ZIP文件
            try (ZipFile zipFile = new ZipFile(tempZipFile.toFile())) {
                if (zipFile.isEncrypted()) {
                    if (password == null || password.isEmpty()) {
                        throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "该ZIP包需要密码，请提供解压密码");
                    }
                    zipFile.setPassword(password.toCharArray());
                }
                zipFile.extractAll(bookDir.toString());
            }

            // 删除临时ZIP文件
            Files.deleteIfExists(tempZipFile);

            // 解析bookData.js获取教材信息
            OfflineBook offlineBook = parseBookInfo(bookDir);

            // 再次检查：解析出教材名称后，判断是否与已有教材重名
            String bookName = offlineBook.getBookName();
            for (OfflineBook book : existingBooks) {
                if (bookName != null && bookName.equals(book.getBookName())) {
                    // 覆盖逻辑：删除旧教材，保留新教材
                    //log.info("教材已存在（名称匹配），执行覆盖操作: {}", book.getBookName());
                    // 1. 删除旧教材（物理删除文件+数据库记录）
                    deleteOfflineBook(book.getId());
                    // 循环继续，确保如果有多个重复的都被删除（理论上不该有多个）
                }
            }

            offlineBook.setUserId(0L); // 公共教材，userId=0
            offlineBook.setImportPath(bookDir.toString());
            offlineBook.setImportTime(LocalDateTime.now());
            offlineBook.setIsDelete(0);

            // 构建index.html的访问URL
            String indexUrl = "http://127.0.0.1:" + serverPort + "/" + OFFLINE_BOOKS_URL_PREFIX
                    + "public/" + bookDirName + "/index.html";
            offlineBook.setIndexUrl(indexUrl);

            // 处理封面图片URL
            if (offlineBook.getCoverImage() != null && !offlineBook.getCoverImage().isEmpty()) {
                String coverUrl = "http://127.0.0.1:" + serverPort + "/" + OFFLINE_BOOKS_URL_PREFIX
                        + "public/" + bookDirName + "/" + offlineBook.getCoverImage();
                offlineBook.setCoverImage(coverUrl);
            }

            // 保存到数据库
            this.save(offlineBook);

            //log.info("成功导入公共离线教材: {}, 路径: {}", offlineBook.getBookName(), bookDir);
            return offlineBook;

        } catch (ZipException e) {
            deleteDirectoryRecursively(bookDir);
            //log.error("解压ZIP文件失败: {}", e.getMessage());
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "解压失败，请检查密码是否正确");
        } catch (IOException e) {
            deleteDirectoryRecursively(bookDir);
            //log.error("导入公共离线教材失败: {}", e.getMessage());
            throw new BusinessException(BusinessErrorEnum.UNKNOWN_ERROR, "导入失败: " + e.getMessage());
        }
    }

    @Override
    public List<OfflineBook> listPublicOfflineBooks() {
        LambdaQueryWrapper<OfflineBook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(OfflineBook::getUserId, 0L) // 公共教材userId=0
                .orderByDesc(OfflineBook::getImportTime);
        return this.list(queryWrapper);
    }

    /**
     * 从bookData.js解析教材基本信息
     */
    private OfflineBook parseBookInfo(Path bookDir) throws IOException {
        OfflineBook offlineBook = new OfflineBook();

        // 尝试查找bookData.js
        Path bookDataPath = bookDir.resolve("bookData.js");

        // 如果直接目录下没有，尝试查找子目录
        if (!Files.exists(bookDataPath)) {
            try (Stream<Path> stream = Files.walk(bookDir, 2)) {
                bookDataPath = stream
                        .filter(p -> p.getFileName().toString().equals("bookData.js"))
                        .findFirst()
                        .orElse(null);
            }
        }

        if (bookDataPath != null && Files.exists(bookDataPath)) {
            // Java 8 兼容方式读取文件
            String content = new String(Files.readAllBytes(bookDataPath), StandardCharsets.UTF_8);

            // 使用正则提取bookInfo JSON
            Pattern pattern = Pattern.compile("const\\s+bookInfo\\s*=\\s*(\\{[^;]+\\});", Pattern.DOTALL);
            Matcher matcher = pattern.matcher(content);

            if (matcher.find()) {
                String bookInfoJson = matcher.group(1);
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode jsonNode = mapper.readTree(bookInfoJson);

                    if (jsonNode.has("textbookName")) {
                        offlineBook.setBookName(jsonNode.get("textbookName").asText());
                    }
                    if (jsonNode.has("authorName")) {
                        offlineBook.setAuthorName(jsonNode.get("authorName").asText());
                    }
                    if (jsonNode.has("description")) {
                        offlineBook.setDescription(jsonNode.get("description").asText());
                    }
                    // 可扩展：classification、addDatetime 等
                } catch (Exception e) {
                    log.warn("解析bookInfo JSON失败，使用默认值: {}", e.getMessage());
                }
            }
        }

        // 如果没有解析到名称，使用目录名
        if (offlineBook.getBookName() == null || offlineBook.getBookName().isEmpty()) {
            offlineBook.setBookName("未命名教材_" + System.currentTimeMillis());
        }

        // 尝试查找封面图片（通常在resource/img目录下，或根目录）
        Path coverPath = findCoverImage(bookDir);
        if (coverPath != null) {
            // 将封面路径转换为可访问的URL（相对路径）
            String relativePath = bookDir.relativize(coverPath).toString().replace("\\", "/");
            offlineBook.setCoverImage(relativePath);
        }

        return offlineBook;
    }

    /**
     * 查找封面图片
     */
    private Path findCoverImage(Path bookDir) {
        // 常见封面图片名称
        String[] coverNames = { "cover.jpg", "cover.png", "textbook_picture.jpg", "textbook_picture.png" };

        // 先在根目录查找
        for (String name : coverNames) {
            Path coverPath = bookDir.resolve(name);
            if (Files.exists(coverPath)) {
                return coverPath;
            }
        }

        // 在resource/img目录查找
        Path imgDir = bookDir.resolve("resource").resolve("img");
        if (Files.exists(imgDir)) {
            for (String name : coverNames) {
                Path coverPath = imgDir.resolve(name);
                if (Files.exists(coverPath)) {
                    return coverPath;
                }
            }

            // 如果没找到特定名称的封面，尝试找第一个图片文件作为封面
            try (Stream<Path> stream = Files.list(imgDir)) {
                return stream
                        .filter(p -> {
                            String fileName = p.getFileName().toString().toLowerCase();
                            return fileName.endsWith(".jpg") || fileName.endsWith(".png") || fileName.endsWith(".jpeg");
                        })
                        .findFirst()
                        .orElse(null);
            } catch (IOException e) {
                log.warn("查找封面图片失败: {}", e.getMessage());
            }
        }

        return null;
    }

    /**
     * 递归删除目录
     */
    private void deleteDirectoryRecursively(Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted((a, b) -> -a.compareTo(b))
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            log.warn("删除文件失败: {}", p);
                        }
                    });
        } catch (IOException e) {
            log.error("删除目录失败: {}", path);
        }
    }
}
