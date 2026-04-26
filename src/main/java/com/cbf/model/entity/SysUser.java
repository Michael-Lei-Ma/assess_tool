package com.cbf.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.io.Serializable;

/**
 * 用户
 *
 */
@TableName(value = "sys_user")
@Data
public class SysUser implements Serializable {

    /**
     * id
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户账号
     */
    private String name ;

    /**
     * 用户密码
     */
    private Integer age ;

    /**
     * 开放平台id
     */
    private String email ;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}