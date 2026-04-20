package com.upc.modular.textbook.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Getter
@Setter
@Accessors(chain = true)
@TableName("textbook_catalog")
public class IdTextbookCatalog extends TextbookCatalog {

    @ApiModelProperty("目录的原始ID")
    @TableField("catalogue_id")
    private Long catalogueId;

    @TableField("user_id")
    private Long userId;
}