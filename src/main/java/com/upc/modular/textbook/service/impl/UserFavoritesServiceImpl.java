package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.utils.SessionInfo;
import com.upc.common.utils.UserUtils;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.modular.textbook.entity.IdTextbook;
import com.upc.modular.textbook.entity.Textbook;
import com.upc.modular.textbook.entity.UserFavorites;
import com.upc.modular.textbook.mapper.TextbookMapper;
import com.upc.modular.textbook.mapper.UserFavoritesMapper;
import com.upc.modular.textbook.param.UserFavoritesPageSearch;
import com.upc.modular.textbook.param.UserFavoritesVO;
import com.upc.modular.textbook.service.ITextbookService;
import com.upc.modular.textbook.service.IUserFavoritesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author fwx
 * @since 2025-08-14
 */
@Service
public class UserFavoritesServiceImpl extends ServiceImpl<UserFavoritesMapper, UserFavorites>
        implements IUserFavoritesService {
    @Autowired
    private ITextbookService textbookService;
    @Autowired
    private UserFavoritesMapper userFavoritesMapper;
    @Autowired
    private TextbookMapper textbookMapper;

    @Override
    public void insertUserFavorites(Long textbookId) {
        SessionInfo sessionInfo = UserUtils.get();
        if (ObjectUtils.isEmpty(sessionInfo)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "用户未登录");
        }
        if (ObjectUtils.isEmpty(textbookId)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参为空");
        }

        // 使用textbookid和userId字段查询
        LambdaQueryWrapper<IdTextbook> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(IdTextbook::getTextbookid, textbookId)
                .eq(IdTextbook::getUserid, sessionInfo.getId());
        IdTextbook textbook = textbookService.getOne(queryWrapper);

        if (ObjectUtils.isEmpty(textbook)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "未找到ID为 " + textbookId + " 的教材");
        }

        if (textbook.getReleaseStatus() == null || textbook.getReleaseStatus() != 1) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "该教材未发布，无法收藏");
        }
        UserFavorites userFavorites = new UserFavorites();

        userFavorites.setUserId(sessionInfo.getId())
                .setTextbookId(textbook.getTextbookid())
                .setClassification(textbook.getClassification())
                .setTextbookName(textbook.getTextbookName());
        boolean saveResult = this.save(userFavorites);
        if (!saveResult) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "收藏失败");
        }

    }

    @Override
    public void deleteUserFavorites(IdParam idParam) {
        if (ObjectUtils.isEmpty(idParam.getIdList())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参为空");
        }
        userFavoritesMapper.deleteBatchIds(idParam.getIdList());
    }

    @Override
    public void deleteUserFavoritesByTextbookId(Long textbookId) {
        SessionInfo sessionInfo = UserUtils.get();
        if (ObjectUtils.isEmpty(sessionInfo)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "用户未登录");
        }
        if (ObjectUtils.isEmpty(textbookId)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "教材ID不能为空");
        }

        // 根据用户ID和教材ID删除收藏记录
        LambdaQueryWrapper<UserFavorites> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserFavorites::getUserId, sessionInfo.getId())
                .eq(UserFavorites::getTextbookId, textbookId);

        boolean deleteResult = this.remove(queryWrapper);
        if (!deleteResult) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "删除收藏失败，可能该教材未被收藏");
        }
    }

    @Override
    public Page<UserFavoritesVO> getPage(UserFavoritesPageSearch param) {
        SessionInfo sessionInfo = UserUtils.get();
        if (ObjectUtils.isEmpty(sessionInfo)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "用户未登录");
        }

        Page<UserFavorites> page = new Page<>(param.getCurrent(), param.getSize());

        LambdaQueryWrapper<UserFavorites> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserFavorites::getUserId, sessionInfo.getId());

        // 过滤未发布的教材 (release_status = 1)
        queryWrapper.inSql(UserFavorites::getTextbookId, "select textbook_id from textbook where release_status = 1");

        if (param.getClassification() != null) {
            queryWrapper.eq(UserFavorites::getClassification, param.getClassification());
        }
        if (param.getTextbookName() != null && !param.getTextbookName().trim().isEmpty()) {
            queryWrapper.like(UserFavorites::getTextbookName, param.getTextbookName().trim());
        }

        if (param.getIsAsc() != null && param.getIsAsc() == 1) {
            queryWrapper.orderByAsc(UserFavorites::getAddDatetime);
        } else {
            queryWrapper.orderByDesc(UserFavorites::getAddDatetime);
        }
        Page<UserFavorites> favoritesPage = this.page(page, queryWrapper);

        /*
         * List<Long> textbookIds = favoritesPage.getRecords().stream()
         * .map(UserFavorites::getTextbookId)
         * .distinct()
         * .collect(Collectors.toList());
         * 
         * Map<Long, Textbook> textbookMap = textbookIds.isEmpty()
         * ? Collections.emptyMap()
         * : textbookService.listByIds(textbookIds).stream()
         * .collect(Collectors.toMap(Textbook::getId, t -> t));
         */
        List<Long> textbookIds = favoritesPage.getRecords().stream()
                .map(UserFavorites::getTextbookId) // 注意：这里是 user_favorites.textbook_id
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        final Map<Long, IdTextbook> textbookMap = textbookIds.isEmpty()
                ? Collections.emptyMap()
                : textbookMapper.selectByTextbookIds(textbookIds).stream()
                        .filter(t -> sessionInfo.getId().equals(t.getUserid())) // 过滤当前用户的教材
                        .collect(Collectors.toMap(IdTextbook::getTextbookid, t -> t));

        List<UserFavoritesVO> voList = favoritesPage.getRecords().stream().map(fav -> {
            UserFavoritesVO vo = new UserFavoritesVO();
            vo.setId(fav.getId());
            vo.setUserId(fav.getUserId());
            vo.setTextbookId(fav.getTextbookId());
            vo.setTextbookName(fav.getTextbookName());
            vo.setClassification(fav.getClassification());
            vo.setAddDatetime(fav.getAddDatetime());

            // 用收藏里的 textbookId（= textbook_id）去 map 里取
            vo.setTextbook(textbookMap.get(fav.getTextbookId()));

            return vo;
        }).collect(Collectors.toList());

        /*
         * List<UserFavoritesVO> voList = favoritesPage.getRecords().stream().map(fav ->
         * {
         * UserFavoritesVO vo = new UserFavoritesVO();
         * vo.setId(fav.getId());
         * vo.setUserId(fav.getUserId());
         * vo.setTextbookId(fav.getTextbookId());
         * vo.setTextbookName(fav.getTextbookName());
         * vo.setClassification(fav.getClassification());
         * vo.setAddDatetime(fav.getAddDatetime());
         * vo.setTextbook(textbookMap.get(fav.getTextbookId()));
         * return vo;
         * }).collect(Collectors.toList());
         */

        // 6. 构造返回分页对象
        Page<UserFavoritesVO> voPage = new Page<>();
        voPage.setCurrent(favoritesPage.getCurrent());
        voPage.setSize(favoritesPage.getSize());
        voPage.setTotal(favoritesPage.getTotal());
        voPage.setRecords(voList);

        return voPage;
    }

    @Override
    public Boolean isFavoriteTextbook(Long textBookId) {
        SessionInfo sessionInfo = UserUtils.get();
        if (ObjectUtils.isEmpty(sessionInfo)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "用户未登录");
        }
        if (textBookId == null) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参为空");
        }

        LambdaQueryWrapper<UserFavorites> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserFavorites::getUserId, sessionInfo.getId());
        queryWrapper.eq(UserFavorites::getTextbookId, textBookId);
        long count = this.count(queryWrapper);
        return count > 0;
    }
}
