package com.upc.modular.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.utils.UserUtils;
import com.upc.modular.user.entity.UserLogin;
import com.upc.modular.user.mapper.UserLoginMapper;
import com.upc.modular.user.service.IUserLoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author la
 * @since 2025-08-28
 */
@Service
public class UserLoginServiceImpl extends ServiceImpl<UserLoginMapper, UserLogin> implements IUserLoginService {

    @Autowired
    private UserLoginMapper userLoginMapper;

    @Override
    public Long getUserId() {
        return UserUtils.get().getId();
    }

    @Override
    public Boolean saveUserId(Long userId) {
        if (ObjectUtils.isEmpty(userId))
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR);
        UserLogin userLogin = userLoginMapper.selectOne(new LambdaQueryWrapper<UserLogin>().eq(UserLogin::getUserId, userId));
        if (userLogin == null) {
            UserLogin newUserLogin = new UserLogin().setUserId(userId);
            return this.save(newUserLogin);
        }
        else return this.updateById(userLogin);
    }
    
    @Override
    public Long getCurrentUserIdByToken(String token) {
        if (ObjectUtils.isEmpty(token)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "token不能为空");
        }
        
        UserLogin userLogin = userLoginMapper.selectOne(
            new LambdaQueryWrapper<UserLogin>().eq(UserLogin::getToken, token)
        );
        
        if (userLogin == null || userLogin.getUserId() == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "无效的token");
        }
        
        return userLogin.getUserId();
    }
}
