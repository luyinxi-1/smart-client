package com.upc.modular.textbook.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.modular.textbook.entity.UserFavorites;
import com.upc.modular.textbook.param.UserFavoritesPageSearch;
import com.upc.modular.textbook.param.UserFavoritesVO;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author fwx
 * @since 2025-08-14
 */
public interface IUserFavoritesService extends IService<UserFavorites> {

    void insertUserFavorites(Long textbookId);

    void deleteUserFavorites(IdParam idParam);

    void deleteUserFavoritesByTextbookId(Long textbookId);

    Page<UserFavoritesVO> getPage(UserFavoritesPageSearch param);

    Boolean isFavoriteTextbook(Long textBookId);
}
