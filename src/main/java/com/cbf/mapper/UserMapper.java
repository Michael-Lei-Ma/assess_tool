package com.cbf.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cbf.model.entity.User;

/**
 * 用户数据库操作
 */
@DS("myDb")
public interface UserMapper extends BaseMapper<User> {

}




