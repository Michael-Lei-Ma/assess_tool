package com.cbf.assess.mapper.assess;


import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.asses.UserCountFeeRateDto;

import java.util.List;

@DS("assess")
public interface AssessUserCountFeeRateMapper{
    List<UserCountFeeRateDto> selectList();
}
