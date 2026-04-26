package com.cbf.assess.service;


import com.cbf.assess.dto.asses.UserCountFeeRateDto;
import com.cbf.assess.dto.ioscar.BusinessGroupScoreDto;
import com.cbf.assess.dto.ioscar.V3UserManagerAdjustScoreDto;
import com.cbf.assess.dto.perf.PerfRepaymentDto;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author zyy
 * @date 2023/7/11
 */
public interface UserCountFeeRateService {

    List<UserCountFeeRateDto> getAssessUserCountFeeRates();

    List<UserCountFeeRateDto> getBusUserCountFeeRates();

    BigDecimal getObversionRate(BusinessGroupScoreDto businessGroupScoreDto, V3UserManagerAdjustScoreDto adjustScoreDto, List<UserCountFeeRateDto> userCountFeeRates);

    BigDecimal getAssObversionRate(PerfRepaymentDto perfRepaymentDto, V3UserManagerAdjustScoreDto adjustScoreDto, List<UserCountFeeRateDto> userCountFeeRates);

}
