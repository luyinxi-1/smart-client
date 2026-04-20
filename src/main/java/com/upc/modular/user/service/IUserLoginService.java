package com.upc.modular.user.service;

import com.upc.modular.user.entity.UserLogin;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author la
 * @since 2025-08-28
 */
public interface IUserLoginService extends IService<UserLogin> {

    Long getUserId();

    Boolean saveUserId(Long userId);
    
    /**
     * 根据token获取当前登录用户的ID
     * @param token 用户token
     * @return 用户ID
     */
    Long getCurrentUserIdByToken(String token);
}
