package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.modular.textbook.entity.LearningAnnotationsAndLabels;
import com.upc.modular.textbook.mapper.LearningAnnotationsAndLabelsMapper;
import com.upc.modular.textbook.service.ILearningAnnotationsAndLabelsService;
import com.upc.modular.textbook.service.ITextbookService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.modular.user.service.IUserLoginService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author la
 * @since 2025-08-27
 */
@Service
public class LearningAnnotationsAndLabelsServiceImpl
        extends ServiceImpl<LearningAnnotationsAndLabelsMapper, LearningAnnotationsAndLabels>
        implements ILearningAnnotationsAndLabelsService {
    @Autowired
    private LearningAnnotationsAndLabelsMapper learningAnnotationsAndLabelsMapper;

    @Autowired
    private IUserLoginService userLoginService;

    @Autowired
    @Lazy
    private ITextbookService textbookService;

    @Override
    public Boolean saveOrUpdateLabels(LearningAnnotationsAndLabels param) {
        if (ObjectUtils.isEmpty(param) || ObjectUtils.isEmpty(param.getCatalogId())
                || ObjectUtils.isEmpty(param.getTextbookId())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }
        Long userId = userLoginService.getUserId();
        if (ObjectUtils.isEmpty(userId)) {
            throw new BusinessException(BusinessErrorEnum.PLEASE_LOGIN, "用户未登录");
        }

        // 检查本地是否已下载该教材
        boolean textbookDownloaded = textbookService.findTextbookIfOwnedBy(param.getTextbookId(), userId) != null;

        // 先尝试发送到服务端
        boolean syncSuccess = false;
        try {
            RestTemplateUtil.postForObject("/learning-annotations-and-labels/saveOrUpdateLabels", null, param,
                    new ParameterizedTypeReference<R<Boolean>>() {
                    });
            syncSuccess = true; // 同步成功
        } catch (ResourceAccessException e) {
            e.printStackTrace();
        } catch (RestClientException e) {
            e.printStackTrace();
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 如果教材未下载到本地且服务端同步成功，则不保存本地
        if (!textbookDownloaded && syncSuccess) {
            System.out.println("批注：教材未离线下载，已同步到服务端，不保存本地");
            return true;
        }

        // 离线状态或教材已下载，则保存到本地
        LambdaQueryWrapper<LearningAnnotationsAndLabels> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(LearningAnnotationsAndLabels::getCatalogId, param.getCatalogId())
                .eq(LearningAnnotationsAndLabels::getTextbookId, param.getTextbookId())
                .eq(LearningAnnotationsAndLabels::getCreator, userId);
        List<LearningAnnotationsAndLabels> learningAnnotationsAndLabels = learningAnnotationsAndLabelsMapper
                .selectList(lambdaQueryWrapper);
        if (ObjectUtils.isEmpty(learningAnnotationsAndLabels)) {
            param.setIsDelete(0);
            if (syncSuccess) {
                param.setSyncStatus(1);
            } else {
                param.setSyncStatus(0);
            }
            return this.save(param);
        }
        LearningAnnotationsAndLabels result = new LearningAnnotationsAndLabels();
        BeanUtils.copyProperties(learningAnnotationsAndLabels.get(0), result);
        result.setContent(param.getContent());
        result.setPositionInfo(param.getPositionInfo());
        if (syncSuccess) {
            result.setSyncStatus(1);
        } else {
            result.setSyncStatus(0);
        }
        return this.updateById(result);
    }

    @Override
    public Boolean batchDetele(IdParam idParam) {
        if (ObjectUtils.isEmpty(idParam) || ObjectUtils.isEmpty(idParam.getIdList())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }

        // 根据ID列表查询对应的标注和批注记录，获取clientUuid
        List<LearningAnnotationsAndLabels> labelsList = this.listByIds(idParam.getIdList());
        if (labelsList.isEmpty()) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "未找到指定的标注和批注");
        }

        // 提取clientUuid列表
        List<String> uuidList = labelsList.stream()
                .map(LearningAnnotationsAndLabels::getClientUuid)
                .filter(ObjectUtils::isNotEmpty)
                .collect(Collectors.toList());

        if (uuidList.isEmpty()) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "标注和批注缺少clientUuid");
        }

        // 构造新的参数对象，包含uuid列表
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("uuidList", uuidList);

        // 先尝试发送到服务端
        boolean syncSuccess = false;
        try {
            // 明确检查服务端返回结果
            Boolean result = RestTemplateUtil.postForObject("/learning-annotations-and-labels/batchDeleteByUuid", null,
                    requestBody, new ParameterizedTypeReference<R<Boolean>>() {
                    });

            // 检查服务端响应状态码
            if (result == null) {
                throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "服务端删除失败，返回结果为空");
            }

            // 只有服务端明确返回删除成功，才执行客户端物理删除
            if (result) {
                syncSuccess = true;
                return this.removeBatchByIds(idParam.getIdList());
            } else {
                throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "服务端删除失败");
            }

        } catch (ResourceAccessException e) {
            // 服务端不在线，标记客户端删除但不实际删除
            e.printStackTrace();
        } catch (RestClientException e) {
            // 与服务端通信失败，标记客户端删除但不实际删除
            e.printStackTrace();
        } catch (BusinessException e) {
            throw e; // 重新抛出业务异常
        } catch (Exception e) {
            // 其他异常，标记客户端删除但不实际删除
            e.printStackTrace();
        }

        // 如果服务端删除失败或无法连接，将客户端笔记标记为删除状态
        if (!syncSuccess) {
            UpdateWrapper<LearningAnnotationsAndLabels> updateWrapper = new UpdateWrapper<>();
            updateWrapper.in("id", idParam.getIdList());
            updateWrapper.set("is_delete", 1);
            updateWrapper.set("sync_status", 0); // 标记为未同步
            this.update(updateWrapper);
            // 返回false表示只是标记删除而非真正删除
            return false;
        }

        return false;
    }

    @Override
    public Boolean batchLogicalDelete(IdParam idParam) {
        // 1. 参数校验
        if (ObjectUtils.isEmpty(idParam) || ObjectUtils.isEmpty(idParam.getIdList())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }

        // 先尝试发送到服务端
        try {
            RestTemplateUtil.postForObject("/learning-annotations-and-labels/batchLogicalDelete", null, idParam,
                    new ParameterizedTypeReference<R<Boolean>>() {
                    });
        } catch (ResourceAccessException e) {
            throw new BusinessException(BusinessErrorEnum.SERVER_OFFLINE, "");
        } catch (RestClientException e) {
            throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "与服务端通信失败: " + e.getMessage());
        } catch (Exception e) {
            // 如果服务端操作失败，仍然在客户端执行
            e.printStackTrace();
        }

        // 2. 构造 UpdateWrapper 来执行批量更新
        UpdateWrapper<LearningAnnotationsAndLabels> updateWrapper = new UpdateWrapper<>();
        // 3. 设置更新条件：WHERE id IN (id1, id2, ...)
        updateWrapper.in("id", idParam.getIdList());
        // 4. 设置要更新的字段值：SET is_delete = 1
        updateWrapper.set("is_delete", 1);
        updateWrapper.set("sync_status", 0); // 同时将同步状态设置为0
        // 5. 执行更新操作
        return this.update(updateWrapper);
    }

    @Override
    public List<LearningAnnotationsAndLabels> selectLabels(Long textbookId) {
        if (ObjectUtils.isEmpty(textbookId) || ObjectUtils.isEmpty(userLoginService.getUserId())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }
        LambdaQueryWrapper<LearningAnnotationsAndLabels> lambdaQueryWrapper = new LambdaQueryWrapper<>();
        lambdaQueryWrapper.eq(LearningAnnotationsAndLabels::getTextbookId, textbookId);
        lambdaQueryWrapper.eq(LearningAnnotationsAndLabels::getCreator, userLoginService.getUserId());
        return learningAnnotationsAndLabelsMapper.selectList(lambdaQueryWrapper);
    }

    /**
     * 删除客户端中已标记为删除(is_delete=1)且已同步(sync_status=1)的学习批注和标注
     * 此方法在数据同步成功后调用，清理已同步到服务端的已删除数据
     *
     * @return 删除的记录数
     */
    public int deleteSyncedDeletedAnnotationsAndLabels() {
        // 构造删除条件：is_delete = 1 且 sync_status = 1
        UpdateWrapper<LearningAnnotationsAndLabels> deleteWrapper = new UpdateWrapper<>();
        deleteWrapper.eq("is_delete", 1);
        deleteWrapper.eq("sync_status", 1);

        // 执行物理删除
        return learningAnnotationsAndLabelsMapper.delete(deleteWrapper);
    }

    /*
     * @Override
     * public boolean checkExistOnServer(String clientUuid) {
     * if (ObjectUtils.isEmpty(clientUuid)) {
     * return false;
     * }
     * 
     * try {
     * // 调用服务端接口检查数据是否存在
     * Boolean result = RestTemplateUtil.postForObject(
     * "/learning-annotations-and-labels/checkExistByUuid",
     * null,
     * clientUuid,
     * new ParameterizedTypeReference<R<Boolean>>() {}
     * );
     * 
     * return result != null && result;
     * } catch (Exception e) {
     * // 发生异常时，默认认为服务端不存在该数据
     * return false;
     * }
     * }
     */
    @Override
    public boolean checkExistOnServer(String clientUuid) {
        if (ObjectUtils.isEmpty(clientUuid)) {
            return false;
        }
        // 直接调用，不包 try-catch
        // 如果网络超时，这里会直接抛出异常，中断整个同步过程
        // Controller 会捕获到异常并提示同步失败，从而保护本地数据不被删除
        Boolean result = RestTemplateUtil.postForObject(
                "/learning-annotations-and-labels/checkExistByUuid", // 注意对应的 URL
                null,
                clientUuid,
                new ParameterizedTypeReference<R<Boolean>>() {
                });
        return result != null && result;
    }
}