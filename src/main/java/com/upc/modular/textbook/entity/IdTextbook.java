package com.upc.modular.textbook.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data

@TableName("textbook")
public class IdTextbook extends Textbook {
    @ApiModelProperty("用户名称")
    @TableField("user_id")
    private Long userid;

    @ApiModelProperty("教材ID")
    @TableField("textbook_id")
    private Long textbookid;
}
