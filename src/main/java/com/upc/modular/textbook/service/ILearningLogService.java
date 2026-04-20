package com.upc.modular.textbook.service;

import com.upc.common.SysDicTypeParam.IdParam;
import com.upc.modular.textbook.entity.LearningLog;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author mjh
 * @since 2025-08-26
 */
public interface ILearningLogService extends IService<LearningLog> {

    Boolean insert(LearningLog learningLog);

    Boolean batchDelete(IdParam idParam);

    Boolean batchLogicDelete(IdParam idParam);
    
    /**
     * 删除客户端中已标记为删除(is_delete=1)且已同步(sync_status=1)的学习日志
     * 此方法在数据同步成功后调用，清理已同步到服务端的已删除数据
     *
     * @return 删除的记录数
     */
    int deleteSyncedDeletedlog();
    /**
     * 检查服务端是否存在具有指定clientUuid的批注和标注
     *
     * @param clientUuid 客户端唯一标识
     * @return true表示服务端存在该数据，false表示服务端不存在该数据
     */
    boolean checkExistOnServer(String clientUuid);

}