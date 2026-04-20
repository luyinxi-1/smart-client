package com.upc.modular.textbook.controller;


import com.upc.common.responseparam.R;
import com.upc.common.utils.SessionInfo;
import com.upc.common.utils.UserUtils;
import com.upc.modular.textbook.entity.TextbookCatalog;
import com.upc.modular.textbook.param.ReadTextbookReturnParam;
import com.upc.modular.textbook.param.TextbookTree;
import com.upc.modular.textbook.service.ITextbookCatalogService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
@RestController
@RequestMapping("/textbook-catalog-client")
@Api(tags = "教材目录")
public class TextbookCatalogController {

    @Resource
    private ITextbookCatalogService textbookCatalogService;
    @ApiOperation(value = "离线查看教材")
    @PostMapping("/readTextbookOffline")
    public R<List<TextbookCatalog>> readTextbook(@RequestParam("textbookId") Long textbookId) {
        // 获取当前登录用户信息
        SessionInfo sessionInfo = UserUtils.get();
        Long currentUserId = (sessionInfo != null) ? sessionInfo.getId() : null;
        
        List<TextbookCatalog> result = textbookCatalogService.readTextbook(textbookId, currentUserId);
        return R.ok(result);
    }

    @ApiOperation(value = "返回教材目录树")
    @PostMapping("/getTextbookCatalogTree")
    public R<List<TextbookTree>> getTextbookCatalogTree(@RequestParam("textbookId") Long textbookId) {
        List<TextbookTree> result = textbookCatalogService.getTextbookCatalogTree(textbookId);
        return R.ok(result);
    }
    @ApiOperation(value = "查看教材指定目录")
    @PostMapping("/readTextbookCatalog")
    public R<List<ReadTextbookReturnParam>> readTextbookCatalog(
            @RequestParam("textbookId") Long textbookId,
            @RequestParam("catalogId") Long catalogId) {
        List<ReadTextbookReturnParam> result = textbookCatalogService.readTextbookCatalog(textbookId, catalogId);
        return R.ok(result);
    }

}