package com.upc.modular.textbook.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.modular.textbook.entity.OfflineBook;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 离线教材包 服务接口
 */
public interface IOfflineBookService extends IService<OfflineBook> {

    /**
     * 导入离线教材ZIP包
     * 
     * @param file     ZIP文件
     * @param password 解压密码（可选）
     * @return 导入成功后的离线教材记录
     */
    OfflineBook importOfflineBook(MultipartFile file, String password);

    /**
     * 获取当前用户的离线教材列表
     * 
     * @return 离线教材列表
     */
    List<OfflineBook> listByCurrentUser();

    /**
     * 获取单个离线教材详情
     * 
     * @param id 离线教材ID
     * @return 离线教材详情，包含访问URL
     */
    OfflineBook getOfflineBookById(Long id);

    /**
     * 删除离线教材（同时删除文件）
     * 
     * @param id 离线教材ID
     */
    void deleteOfflineBook(Long id);

    /**
     * 公共导入离线教材ZIP包（无需登录）
     * 如果已导入过相同教材，直接返回已有记录
     * 
     * @param file     ZIP文件
     * @param password 解压密码（可选）
     * @return 离线教材记录
     */
    OfflineBook importPublicOfflineBook(MultipartFile file, String password);

    /**
     * 获取所有公共离线教材列表（无需登录）
     * 
     * @return 所有公共离线教材列表
     */
    List<OfflineBook> listPublicOfflineBooks();
}
