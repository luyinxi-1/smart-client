package com.upc.modular.textbook.controller;

import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.common.utils.SessionInfo;
import com.upc.common.utils.UserUtils;
import com.upc.modular.textbook.dto.VersionCheckResultDto;
import com.upc.modular.textbook.param.TextbookPageReturnParam;
import com.upc.modular.textbook.service.ITextbookService;
import com.upc.modular.textbook.service.IUserFavoritesService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
@Api(tags = "教材管理")
@RestController
@RequestMapping("/textbook-client")
public class TextbookController {
    @Autowired
    private ITextbookService textbookService;
    
    @Autowired
    private IUserFavoritesService userFavoritesService;
    
    private static final Logger log = LoggerFactory.getLogger(TextbookController.class);
    @ApiOperation(value = "下载教材")
    @PostMapping("/downloadTextbook")
    public R downloadTextbook(@RequestParam Long textbookId) {
        // 先检查服务端该用户书架上是否有这本书
        Map<String, Object> params = new HashMap<>();
        params.put("textBookId", textbookId);
        
        try {
            // 向服务端发送请求，检查用户书架上是否有这本书
            Boolean hasTextbook = RestTemplateUtil.postForObject(
                "/user-favorites/isFavoriteTextbook",
                params,
                null,
                new ParameterizedTypeReference<R<Boolean>>() {}
            );
            
            if (hasTextbook != null && hasTextbook) {
                // 用户书架上有这本书，执行下载操作
                textbookService.downloadTextbook(textbookId);
                return R.ok();
            } else {
                // 用户书架上没有这本书，不允许下载
                return R.commonReturn(403, "用户书架上没有这本书，无法下载", null);
            }
        } catch (Exception e) {
            // 服务端请求失败或其他异常
            if (e.getMessage().contains("本地已存在"))
                throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "，本地已存在");
            log.error("下载教材时发生错误: textbookId={}, error={}", textbookId, e.getMessage(), e);
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "，下载失败");
        }
    }
    @ApiOperation(value = "删除教材")
    @PostMapping("/deleteTextbook")
    public R deleteTextbook(@RequestParam Long textbookId) {
        textbookService.deleteTextbook(textbookId);
        try {
            // 同时将教材从书架中移除
            userFavoritesService.deleteUserFavoritesByTextbookId(textbookId);
        } catch (BusinessException e) {
            // 如果移除书架失败，只记录日志不中断主要流程
            log.warn("移除教材{}从书架时发生错误: {}", textbookId, e.getMessage());
        }
        return R.ok();
    }
@ApiOperation(value = "检查指定教材版本是否有可用更新")
@GetMapping("/check-version")
public R<VersionCheckResultDto> checkVersion(@RequestParam Long textbookId) {
    try {
        SessionInfo sessionInfo = UserUtils.get();
        if (sessionInfo == null || sessionInfo.getId() == null) {
            throw new BusinessException(BusinessErrorEnum.NOT_PERMISSIONS, "无法获取当前用户信息，请重新登录");
        }
        Long currentUserId = sessionInfo.getId();
        log.info("Controller: 收到版本检查请求，教材ID: {}, 当前用户ID: {}", textbookId, currentUserId);
        VersionCheckResultDto resultDto = textbookService.checkVersionForUser(textbookId, currentUserId);
        return R.ok(resultDto);
    } catch (BusinessException e) {
        log.warn("版本检查业务异常: code={}, message={}", e.getCommonError().getErrCode(), e.getMessage());
        return R.commonReturn(e.getCommonError().getErrCode(), e.getMessage(), null);
    } catch (Exception e) {
        log.error("版本检查时发生未知系统异常", e);
        return R.commonReturn(500, "系统繁忙，请稍后重试", null);
    }
}
    @ApiOperation(value = "查询单本教材详情")
    @PostMapping("/getOneTextbookDetails")
    public R<TextbookPageReturnParam> getOneTextbookDetails(@RequestParam("textbookId") Long textbookId) {
        return R.ok(textbookService.getOneTextbookDetails(textbookId));
    }

}




