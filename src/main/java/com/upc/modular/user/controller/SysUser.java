package com.upc.modular.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.modular.client.service.IServerStatusService;
import com.upc.modular.user.entity.UserLogin;
import com.upc.modular.user.param.UserLoginParam;
import com.upc.modular.user.param.UserLoginResultParam;
import com.upc.modular.user.service.impl.UserLoginServiceImpl;
import com.upc.common.utils.UserInfoToRedis;
import io.swagger.annotations.Api;
import net.sf.jsqlparser.expression.DateTimeLiteralExpression;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.util.List;

import static com.upc.common.exception.BusinessErrorEnum.LOGIN_FAIL;
import static com.upc.common.exception.BusinessErrorEnum.STUDENT_NOT_EXIST;
@Api(tags = "用户管理")
@RestController
@RequestMapping("/sys-user")
public class SysUser {

    @Autowired
    private IServerStatusService serverStatusService;

    @Autowired
    private UserLoginServiceImpl userLoginService;

    @PostMapping("/login")
    public R<UserLoginResultParam> login(@RequestBody UserLoginParam userLogin, HttpServletRequest request) {
        boolean online = serverStatusService.isServerOnline();
        if (online) {
            try {
                UserLoginResultParam userLoginResultParam = RestTemplateUtil.postForObject(
                        "/sys-user/login",
                        null,
                        userLogin,
                        new ParameterizedTypeReference<R<UserLoginResultParam>>() {
                        });

                // ======== 调试日志 - 开始 ========
                System.out.println("========== 登录接口调试日志 ==========");
                System.out.println("服务端返回 token: " + userLoginResultParam.getToken());
                System.out.println("服务端返回 userId: " + userLoginResultParam.getUserId());
                System.out.println("服务端返回 nickname: " + userLoginResultParam.getNickname());
                System.out.println("userLoginResultParam 对象: " + userLoginResultParam);
                System.out.println("======================================");
                // ======== 调试日志 - 结束 ========

                // 直接从登录返回中获取昵称（服务端已修改返回nickname）
                String nickname = userLoginResultParam.getNickname();

                // 登录成功，更新/新增登录信息（包含nickname）
                List<UserLogin> userLoginlist = userLoginService.list(
                        new LambdaQueryWrapper<UserLogin>().eq(UserLogin::getUserId, userLoginResultParam.getUserId()));
                if (!userLoginlist.isEmpty()) {
                    UserLogin userLogin1 = new UserLogin();
                    userLogin1.setUserId(userLoginResultParam.getUserId());
                    userLogin1.setUsername(userLogin.getUsername());
                    userLogin1.setPassword(userLogin.getPassword());
                    userLogin1.setToken(userLoginResultParam.getToken());
                    userLogin1.setNickname(nickname); // 保存昵称
                    userLogin1.setOperationDatetime(LocalDateTime.now());
                    userLoginService.update(
                            userLogin1, new LambdaQueryWrapper<UserLogin>()
                                    .eq(UserLogin::getUserId, userLoginResultParam.getUserId()));
                } else {
                    UserLogin userLogin1 = new UserLogin();
                    userLogin1.setUserId(userLoginResultParam.getUserId());
                    userLogin1.setUsername(userLogin.getUsername());
                    userLogin1.setPassword(userLogin.getPassword());
                    userLogin1.setToken(userLoginResultParam.getToken());
                    userLogin1.setNickname(nickname); // 保存昵称
                    userLogin1.setAddDatetime(LocalDateTime.now());
                    userLogin1.setOperationDatetime(LocalDateTime.now());
                    userLoginService.save(userLogin1);
                }

                return R.ok(userLoginResultParam);
            } catch (BusinessException e) {
                throw new BusinessException(e.getCommonError(), e.getMessage());
            } catch (Exception e) {
                e.printStackTrace();
                return R.fail("登录失败: " + e.getMessage());
            }
        } else {
            // 离线登录
            List<UserLogin> userLoginList = userLoginService.list(new LambdaQueryWrapper<UserLogin>()
                    .eq(UserLogin::getUsername, userLogin.getUsername()));
            if (userLoginList.isEmpty())
                return R.fail("登录失败，设备上用户首次登录需在线环境");
            if (!userLoginList.get(0).getPassword().equals(userLogin.getPassword()))
                throw new BusinessException(LOGIN_FAIL);
            UserLoginResultParam resultParam = new UserLoginResultParam();
            resultParam.setToken(userLoginList.get(0).getToken());
            resultParam.setUserId(userLoginList.get(0).getUserId());
            resultParam.setNickname(userLoginList.get(0).getNickname()); // 返回缓存的昵称
            return R.ok(resultParam);
        }
    }
}
