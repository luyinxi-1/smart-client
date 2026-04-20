package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.utils.UserUtils;
import com.upc.modular.textbook.entity.LearningAnnotationsAndLabels;
import com.upc.modular.textbook.entity.LearningLog;
import com.upc.modular.textbook.mapper.LearningLogMapper;
import com.upc.modular.textbook.service.ILearningLogService;
import com.upc.modular.textbook.service.ITextbookService;
import org.springframework.context.annotation.Lazy;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.modular.user.service.IUserLoginService;
import org.springframework.beans.factory.annotation.Autowired;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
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
 * @author mjh
 * @since 2025-08-26
 */
@Service
public class LearningLogServiceImpl extends ServiceImpl<LearningLogMapper, LearningLog> implements ILearningLogService {

    @Autowired
    @Lazy
    private ITextbookService textbookService;

    @Autowired
    private IUserLoginService userLoginService;

    @Override
    public Boolean insert(LearningLog learningLog) {
        if (ObjectUtils.isEmpty(learningLog) || ObjectUtils.isEmpty(learningLog.getTextbookId())
                || ObjectUtils.isEmpty(learningLog.getCatalogueId())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }

        Long userId = userLoginService.getUserId();

        // 检查本地是否已下载该教材
        boolean textbookDownloaded = textbookService.findTextbookIfOwnedBy(learningLog.getTextbookId(), userId) != null;

        // 先尝试发送到服务端
        boolean syncSuccess = false;
        try {
            RestTemplateUtil.postForObject("/learning-log/insert", null, learningLog,
                    new ParameterizedTypeReference<R<Boolean>>() {
                    });
            syncSuccess = true; // 同步成功
        } catch (ResourceAccessException e) {
            // 服务端不在线，仅本地保存
        } catch (RestClientException e) {
            // 与服务端通信失败，仅本地保存
        } catch (Exception e) {
            // 其他异常，仅本地保存
        }

        // 如果教材未下载到本地且服务端同步成功，则不保存本地
        if (!textbookDownloaded && syncSuccess) {
            System.out.println("日志：教材未离线下载，已同步到服务端，不保存本地");
            return true;
        }

        // 离线状态或教材已下载，则保存到本地
        learningLog.setIsDelete(0);
        if (syncSuccess) {
            learningLog.setSyncStatus(1); // 同步成功设为1
        } else {
            learningLog.setSyncStatus(0); // 同步失败设为0
        }
        return this.save(learningLog);
    }

    @Override
    public Boolean batchDelete(IdParam idParam) {
        if (ObjectUtils.isEmpty(idParam) || ObjectUtils.isEmpty(idParam.getIdList())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }

        // 根据ID列表查询对应的笔记记录，获取clientUuid
        List<LearningLog> logList = this.listByIds(idParam.getIdList());
        if (logList.isEmpty()) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "未找到指定的学习日志");
        }

        // 提取clientUuid列表
        List<String> uuidList = logList.stream()
                .map(LearningLog::getClientUuid)
                .filter(ObjectUtils::isNotEmpty)
                .collect(Collectors.toList());

        if (uuidList.isEmpty()) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "学习日志缺少clientUuid");
        }

        // 构造新的参数对象，包含uuid列表
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("uuidList", uuidList);
        boolean syncSuccess = false;
        // 先尝试发送到服务端
        try {
            // 明确检查服务端返回结果
            Boolean result = RestTemplateUtil.postForObject("/learning-log/batchDeleteByUuid", null, requestBody,
                    new ParameterizedTypeReference<R<Boolean>>() {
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

            /*
             * } catch (ResourceAccessException e) {
             * throw new BusinessException(BusinessErrorEnum.SERVER_OFFLINE,
             * "服务端不在线，请稍后再试");
             * } catch (RestClientException e) {
             * throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "与服务端通信失败: " +
             * e.getMessage());
             * } catch (BusinessException e) {
             * throw e; // 重新抛出业务异常
             * } catch (Exception e) {
             * e.printStackTrace();
             * throw new BusinessException(BusinessErrorEnum.BUSINESS_ERROR, "服务端删除异常: " +
             * e.getMessage());
             * }
             */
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
        if (!syncSuccess) {
            UpdateWrapper<LearningLog> updateWrapper = new UpdateWrapper<>();
            updateWrapper.in("id", idParam.getIdList());
            updateWrapper.set("is_delete", 1);
            updateWrapper.set("sync_status", 0); // 标记为未同步
            this.update(updateWrapper);
            // 返回false表示只是标记删除而非真正删除
            return false;
        }
        return true;
    }

    @Override
    public Boolean batchLogicDelete(IdParam idParam) {
        if (ObjectUtils.isEmpty(idParam) || ObjectUtils.isEmpty(idParam.getIdList())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }

        // 先尝试发送到服务端
        try {
            RestTemplateUtil.postForObject("/learning-log/batchLogicDelete", null, idParam,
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

        UpdateWrapper<LearningLog> updateWrapper = new UpdateWrapper<>();
        updateWrapper.set("is_delete", 1);
        updateWrapper.set("sync_status", 0); // 同时将同步状态设置为0

        updateWrapper.in("id", idParam.getIdList());

        return this.update(updateWrapper);
    }

    /**
     * 删除客户端中已标记为删除(is_delete=1)且已同步(sync_status=1)的学习日志
     * 此方法在数据同步成功后调用，清理已同步到服务端的已删除数据
     *
     * @return 删除的记录数
     */
    public int deleteSyncedDeletedlog() {
        // 构造删除条件：is_delete = 1 且 sync_status = 1
        UpdateWrapper<LearningLog> deleteWrapper = new UpdateWrapper<>();
        deleteWrapper.eq("is_delete", 1);
        deleteWrapper.eq("sync_status", 1);

        // 执行物理删除
        return baseMapper.delete(deleteWrapper);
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
     * "/learning-log/checkExistByUuid",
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
                "/learning-log/checkExistByUuid", // 注意对应的 URL
                null,
                clientUuid,
                new ParameterizedTypeReference<R<Boolean>>() {
                });
        return result != null && result;
    }
}