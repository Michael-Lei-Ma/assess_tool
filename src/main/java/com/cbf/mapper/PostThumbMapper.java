package com.cbf.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cbf.model.entity.PostThumb;

/**
 * 帖子点赞数据库操作
 */
@DS("myDb")
public interface PostThumbMapper extends BaseMapper<PostThumb> {

}




