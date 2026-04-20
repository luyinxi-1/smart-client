package com.upc.modular.client.service;

/**
 * 服务端状态服务接口
 *
 * @author lingma
 * @since 2025-11-05
 */
public interface IServerStatusService {

    /**
     * 检查服务端是否在线
     *
     * @return true表示在线，false表示离线
     */
    boolean isServerOnline();
}