package com.upc.modular.client.service.impl;

import com.upc.common.exception.BusinessException;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.common.responseparam.R;
import com.upc.modular.client.service.IServerStatusService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

/**
 * 服务端状态服务实现类
 *
 * @author lingma
 * @since 2025-11-05
 */
@Service
public class ServerStatusServiceImpl implements IServerStatusService {

    @Value("${baseurl}")
    private String baseUrl;
    @Override
    public boolean isServerOnline() {

        // 2. 再用 1 秒超时时间访问 /health/check
        try {
            RestTemplateUtil.getForObjectWithTimeout(
                    "/health/check",
                    Collections.emptyMap(),
                    new ParameterizedTypeReference<R<String>>() {},
                    2000  // 1 秒
            );
            // 能走到这里说明 1 秒内收到了正常响应
            return true;
        } catch (ResourceAccessException e) {
            // 超时 / 连接失败
            return false;
        } catch (BusinessException e) {
            // 说明请求到了服务端，只是业务异常，网络是通的
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            // 其它异常，谨慎一点，当作离线
            return false;
        }
    }



    /**
     * 快速判断本机是否有可用网络（非 loopback 网卡 up）
     */
    private boolean hasLocalNetwork() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return false;
            }

            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                // 排除回环网卡和未启用网卡
                if (!ni.isLoopback() && ni.isUp()) {
                    return true;
                }
            }
        } catch (SocketException e) {
            // 这里按需打日志就行，不影响业务
            // log.warn("Check local network error", e);
            return false;
        }
        return false;
    }


}