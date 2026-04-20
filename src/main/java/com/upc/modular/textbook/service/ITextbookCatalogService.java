package com.upc.modular.textbook.service;

import com.upc.modular.textbook.entity.TextbookCatalog;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.modular.textbook.param.ReadTextbookReturnParam;
import com.upc.modular.textbook.param.TextbookTree;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
public interface ITextbookCatalogService extends IService<TextbookCatalog> {

    List<TextbookCatalog> readTextbook(Long textbookId);
    
    List<TextbookCatalog> readTextbook(Long textbookId, Long userId);
    List<TextbookTree> getTextbookCatalogTree(Long textbookId);
    List<ReadTextbookReturnParam> readTextbookCatalog(Long textbookId, Long catalogId);

}