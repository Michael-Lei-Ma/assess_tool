package com.cbf.assess.mapper.ioscar.cbc;


import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.asses.UserCountFeeRateDto;

import java.util.List;

@DS("customer_cbc")
public interface CBCUserCountFeeRateMapper {
    List<UserCountFeeRateDto> selectList();
}
