package com.upc.modular.textbook.dto;
import lombok.Data;
@Data
public class VersionCheckResultDto {
    /**
     * 更新动作指令
     * REQUIRE_UPDATE: 需要更新
     * UP_TO_DATE_UNPUBLISHED: 未发布，无需更新
     * UP_TO_DATE: 已是最新版本
     * UNAVAILABLE: 教材在服务器上不可用
     */
    private String updateAction;

    /**
     * 服务器上的最新版本号（仅在需要更新时提供）
     */
    private String serverVersion;

    /**
     * 给前端显示的提示信息
     */
    private String message;
}