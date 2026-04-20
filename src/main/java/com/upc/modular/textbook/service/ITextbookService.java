package com.upc.modular.textbook.service;

import com.upc.common.responseparam.R;
import com.upc.modular.textbook.dto.VersionCheckResultDto;
import com.upc.modular.textbook.entity.IdTextbook;
import com.upc.modular.textbook.entity.Textbook;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.modular.textbook.param.TextbookPageReturnParam;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
public interface ITextbookService extends IService<IdTextbook> {

    void downloadTextbook(Long textbookId);
    
    void addToLocalBookshelf(Long textbookId);
    
    //删除教材
    void deleteTextbook(Long textbookId);

    Textbook findTextbookIfOwnedBy(Long textbookId, Long userId);

    VersionCheckResultDto checkVersionForUser(Long textbookId, Long userId);

    TextbookPageReturnParam getOneTextbookDetails(Long textbookId);



}
