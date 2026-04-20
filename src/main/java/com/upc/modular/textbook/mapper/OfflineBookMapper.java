package com.upc.modular.textbook.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.upc.modular.textbook.entity.OfflineBook;
import org.apache.ibatis.annotations.Mapper;

/**
 * 离线教材包 Mapper 接口
 */
@Mapper
public interface OfflineBookMapper extends BaseMapper<OfflineBook> {
}
