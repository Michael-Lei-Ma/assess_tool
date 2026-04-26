package com.cbf.assess.mapper;

import com.cbf.assess.model.TResultMsg;


public interface TResultMsgMapper {
    TResultMsg selectByPrimaryKey(Long id);

    int insertSelective(TResultMsg resultMsg);
}
