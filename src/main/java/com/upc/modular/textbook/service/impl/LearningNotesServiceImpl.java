package com.upc.modular.textbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.common.exception.BusinessErrorEnum;
import com.upc.common.exception.BusinessException;
import com.upc.common.responseparam.R;
import com.upc.common.utils.RestTemplateUtil;
import com.upc.common.utils.UserUtils;
import com.upc.modular.textbook.entity.LearningNotes;
import com.upc.modular.textbook.mapper.LearningNotesMapper;
import com.upc.modular.textbook.param.LearningNotesPageReturnParam;
import com.upc.modular.textbook.param.LearningNotesPageSearchParam;
import com.upc.modular.textbook.service.ILearningNotesService;
import com.upc.modular.textbook.service.ITextbookService;
import org.springframework.context.annotation.Lazy;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.upc.modular.user.service.IUserLoginService;
import org.jsoup.Jsoup;
import org.springframework.beans.factory.annotation.Autowired;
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
public class LearningNotesServiceImpl extends ServiceImpl<LearningNotesMapper, LearningNotes>
        implements ILearningNotesService {

    @Autowired
    private LearningNotesMapper learningNotesMapper;

    @Autowired
    private IUserLoginService userLoginService;

    @Autowired
    @Lazy
    private ITextbookService textbookService;

    @Override
    public Boolean insert(LearningNotes learningNotes) {
        if (ObjectUtils.isEmpty(learningNotes)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }
        Long userId = userLoginService.getUserId();
        if (ObjectUtils.isEmpty(userId)) {
            throw new BusinessException(BusinessErrorEnum.PLEASE_LOGIN, "用户未登录");
        }

        // 检查本地是否已下载该教材
        boolean textbookDownloaded = textbookService.findTextbookIfOwnedBy(learningNotes.getTextbookId(),
                userId) != null;

        // 先尝试发送到服务端
        boolean syncSuccess = false;
        try {
            RestTemplateUtil.postForObject("/learning-notes/insert", null, learningNotes,
                    new ParameterizedTypeReference<R<Boolean>>() {
                    });
            syncSuccess = true; // 同步成功
        } catch (ResourceAccessException e) {
            // 服务端不在线，记录错误但仍在客户端保存数据
            e.printStackTrace();
        } catch (RestClientException e) {
            // 与服务端通信失败，记录错误但仍在客户端保存数据
            e.printStackTrace();
        } catch (Exception e) {
            // 如果服务端操作失败，仍然在客户端保存
            e.printStackTrace();
        }

        // 如果教材未下载到本地且服务端同步成功，则不保存本地
        if (!textbookDownloaded && syncSuccess) {
            System.out.println("教材未离线下载，已同步到服务端，不保存本地");
            return true;
        }

        // 离线状态或教材已下载，则保存到本地
        learningNotes.setIsDelete(0);
        if (syncSuccess) {
            learningNotes.setSyncStatus(1); // 同步成功设为1
        } else {
            learningNotes.setSyncStatus(0); // 同步失败设为0
        }

        System.out.println("准备保存到本地, ID=" + learningNotes.getId() + ", clientUuid=" + learningNotes.getClientUuid());
        boolean result = this.save(learningNotes);
        System.out.println("本地保存结果: " + result);
        return result;
    }

    @Override
    public Boolean batchDelete(IdParam idParam) {
        if (ObjectUtils.isEmpty(idParam) || ObjectUtils.isEmpty(idParam.getIdList())) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }

        // 根据ID列表查询对应的笔记记录，获取clientUuid
        List<LearningNotes> notesList = this.listByIds(idParam.getIdList());
        if (notesList.isEmpty()) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "未找到指定的学习笔记");
        }

        // 提取clientUuid列表
        List<String> uuidList = notesList.stream()
                .map(LearningNotes::getClientUuid)
                .filter(ObjectUtils::isNotEmpty)
                .collect(Collectors.toList());

        if (uuidList.isEmpty()) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "学习笔记缺少clientUuid");
        }

        // 构造新的参数对象，包含uuid列表
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("uuidList", uuidList);

        // 先尝试发送到服务端
        boolean syncSuccess = false;
        try {
            // 明确检查服务端返回结果
            Boolean result = RestTemplateUtil.postForObject("/learning-notes/batchDeleteByUuid", null, requestBody,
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
            UpdateWrapper<LearningNotes> updateWrapper = new UpdateWrapper<>();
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
    public Boolean updateNotes(LearningNotes param) {
        if (ObjectUtils.isEmpty(param)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }

        // 获取要更新的学习笔记的clientUuid
        String clientUuid = param.getClientUuid();
        if (ObjectUtils.isEmpty(clientUuid)) {
            // 如果没有clientUuid，则尝试从数据库中获取
            LearningNotes existingNote = this.getById(param.getId());
            if (existingNote != null) {
                clientUuid = existingNote.getClientUuid();
            }
        }

        // 先尝试发送到服务端，使用clientUuid进行更新
        boolean syncSuccess = false;
        try {
            // 构造请求参数，包含clientUuid和要更新的笔记内容
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("clientUuid", clientUuid);
            requestBody.put("content", param.getContent());
            requestBody.put("noteName", param.getNoteName());
            requestBody.put("textbookId", param.getTextbookId());
            requestBody.put("catalogueId", param.getCatalogueId());
            requestBody.put("positionInfo", param.getPositionInfo());

            RestTemplateUtil.postForObject("/learning-notes/updateNotesbyUUID", null, requestBody,
                    new ParameterizedTypeReference<R<Boolean>>() {
                    });
            syncSuccess = true; // 同步成功
        } catch (ResourceAccessException e) {
            // 服务端不在线，记录错误但仍在客户端保存数据
            e.printStackTrace();
        } catch (RestClientException e) {
            // 与服务端通信失败，记录错误但仍在客户端保存数据
            e.printStackTrace();
        } catch (Exception e) {
            // 如果服务端操作失败，仍然在客户端执行
            e.printStackTrace();
        }

        // 检查本地是否有这条记录（按 clientUuid 查找）
        LearningNotes localNote = this.getOne(
                new LambdaQueryWrapper<LearningNotes>().eq(LearningNotes::getClientUuid, clientUuid));

        // 如果本地没有这条记录，只需服务端更新成功即可
        if (localNote == null) {
            System.out.println("本地无此笔记记录，仅更新服务端");
            return syncSuccess;
        }

        // 本地有记录，使用本地 ID 进行更新
        param.setId(localNote.getId());
        param.setIsDelete(0);
        if (syncSuccess) {
            param.setSyncStatus(1); // 同步成功设为1
        } else {
            param.setSyncStatus(0); // 同步失败设为0
        }

        return this.updateById(param);
    }

    @Override
    public Page<LearningNotesPageReturnParam> getAllPage(LearningNotesPageSearchParam param) {
        Page<LearningNotesPageReturnParam> page = new Page<>(param.getCurrent(), param.getSize());
        Page<LearningNotesPageReturnParam> resultPage = learningNotesMapper.getPage(page, param);

        for (LearningNotesPageReturnParam record : resultPage.getRecords()) {
            // 清洗章节名称
            if (record.getCatalogName() != null) {
                String rawHtml = record.getCatalogName();
                String plainText = Jsoup.parse(rawHtml).text(); // 去除HTML标签
                // plainText = extractMeaningfulCatalogName(plainText); // 可选：进一步提取章节核心内容
                record.setCatalogName(plainText);
            }
        }

        return resultPage;
    }

    @Override
    public LearningNotes getOneNote(Long id) {
        if (ObjectUtils.isEmpty(id)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "传参不能为空");
        }
        return learningNotesMapper.selectById(id);
    }

    @Override
    public LearningNotes getNoteByClientUuid(String clientUuid) {
        if (ObjectUtils.isEmpty(clientUuid)) {
            throw new BusinessException(BusinessErrorEnum.PARAMETER_VALIDATION_ERROR, "clientUuid不能为空");
        }
        return learningNotesMapper.selectByClientUuid(clientUuid);
    }

    @Override
    public Page<LearningNotesPageReturnParam> getMyPage(LearningNotesPageSearchParam param) {
        Page<LearningNotesPageReturnParam> page = new Page<>(param.getCurrent(), param.getSize());
        Long id = userLoginService.getUserId();
        Page<LearningNotesPageReturnParam> resultPage = learningNotesMapper.getMyPage(page, param, id);

        for (LearningNotesPageReturnParam record : resultPage.getRecords()) {
            // 清洗章节名称
            if (record.getCatalogName() != null) {
                String rawHtml = record.getCatalogName();
                String plainText = Jsoup.parse(rawHtml).text(); // 去除HTML标签
                // plainText = extractMeaningfulCatalogName(plainText); // 可选：进一步提取章节核心内容
                record.setCatalogName(plainText);
            }
        }

        return resultPage;
    }

    @Override
    public Page<LearningNotesPageReturnParam> getMyNotesTextbookCenter(LearningNotesPageSearchParam param) {
        Page<LearningNotesPageReturnParam> page = new Page<>(param.getCurrent(), param.getSize());
        Long id = UserUtils.get().getId();
        Page<LearningNotesPageReturnParam> resultPage = learningNotesMapper.getMyNotesTextbookCenter(page, param, id);

        for (LearningNotesPageReturnParam record : resultPage.getRecords()) {
            // 清洗章节名称
            if (record.getCatalogName() != null) {
                String rawHtml = record.getCatalogName();
                String plainText = Jsoup.parse(rawHtml).text(); // 去除HTML标签
                record.setCatalogName(plainText);
            }
        }

        return resultPage;
    }

    private String extractMeaningfulCatalogName(String text) {
        if (text == null)
            return null;
        // 用正则剔除前缀编号（如 1.1 或 2.3.4）
        return text.replaceFirst("^[\\d\\.]+\\s*", "").trim();
    }

    /**
     * 删除客户端中已标记为删除(is_delete=1)且已同步(sync_status=1)的学习笔记
     * 此方法在数据同步成功后调用，清理已同步到服务端的已删除数据
     *
     * @return 删除的记录数
     */
    public int deleteSyncedDeletedNotes() {
        // 构造删除条件：is_delete = 1 且 sync_status = 1
        UpdateWrapper<LearningNotes> deleteWrapper = new UpdateWrapper<>();
        deleteWrapper.eq("is_delete", 1);
        deleteWrapper.eq("sync_status", 1);

        // 执行物理删除
        return learningNotesMapper.delete(deleteWrapper);
    }

    @Override
    public boolean checkExistOnServer(String clientUuid) {
        if (ObjectUtils.isEmpty(clientUuid)) {
            return false;
        }
        // 直接调用，不包 try-catch
        // 如果网络超时，这里会直接抛出异常，中断整个同步过程
        // Controller 会捕获到异常并提示同步失败，从而保护本地数据不被删除
        Boolean result = RestTemplateUtil.postForObject(
                "/learning-notes/checkExistByUuid", // 注意对应的 URL
                null,
                clientUuid,
                new ParameterizedTypeReference<R<Boolean>>() {
                });
        return result != null && result;
    }
}