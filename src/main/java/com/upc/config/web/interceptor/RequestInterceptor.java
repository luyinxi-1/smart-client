package com.upc.config.web.interceptor;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upc.common.exception.BusinessException;
import com.upc.common.utils.SessionInfo;
import com.upc.common.utils.UserUtils;
import com.upc.modular.user.entity.UserLogin;
import com.upc.modular.user.mapper.UserLoginMapper;
import com.upc.modular.user.service.impl.UserLoginServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.MapPropertySource;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.upc.common.exception.BusinessErrorEnum.PLEASE_LOGIN;

/**
 * 校验token的拦截器，如果token校验通过就把信息存到redis
 *
 * @author xth
 * 拦截器
 */
@Slf4j
@Component
public class RequestInterceptor implements HandlerInterceptor {

    @Autowired
    private UserLoginMapper userLoginMapper;

    @Autowired
    private UserLoginServiceImpl userLoginService;

    /**
     * preHandle方法是进行处理器拦截用的，该方法将在Controller处理之前进行调用
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {

        SessionInfo sessionInfo = new SessionInfo();
        // 取出请求头的token
        String token = request.getHeader("token");
        // 获取并设置用户id
        UserLogin userLogin = null;
        if (ObjectUtils.isNotEmpty(token)) {
            List<UserLogin> userLogins = userLoginService.list(new LambdaQueryWrapper<UserLogin>().eq(UserLogin::getToken, token));
            if (userLogins.isEmpty())
                throw new BusinessException(PLEASE_LOGIN);
            // 不为空
            sessionInfo.setToken(token);
            userLogin = userLogins.get(0);
        }
        else {
            throw new BusinessException(PLEASE_LOGIN);
        }

        if (userLogin != null && userLogin.getUserId() != null)
            sessionInfo.setId(userLogin.getUserId());
        else
            sessionInfo.setId(0L);
        UserUtils.set(sessionInfo);

        return true;
    }
    /**
     * 该方法也是需要当前对应的拦截器的preHandle方法的返回值为true时才会执行。
     * 该方法将在整个请求完成之后，也就是DispatcherServlet渲染了视图执行。
     * （这个方法的主要作用是用于清理资源的）
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserUtils.clear();
    }

}
