package com.cbf.assess.mapper.ioscar.cbe;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.ioscar.AccountRepaymentAdjustUserScore;
import com.cbf.assess.dto.ioscar.BusinessScoreDto;
import com.cbf.assess.dto.ioscar.V3UserAdjustScoreDto;
import com.cbf.assess.dto.ioscar.V3UserManagerAdjustScoreDto;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 *
 * @author hujl
 * cbe模块 业务侧调整分值
 */

@DS("customer_cbe")
public interface AccountRepaymentAdjustCBEMapper {


    Integer getCBENormalAdjustCount(@Param("year") Integer year, @Param("month") Integer month);


    BigDecimal getCBENormalAdjustTotalScore(@Param("year") Integer year, @Param("month") Integer month);

    List<AccountRepaymentAdjustUserScore> getNormalCbeRepaymentAdjustDetails(@Param("year") Integer year, @Param("month") Integer month,
                                                                             List<Long> userIds);
    List<BusinessScoreDto> getCBENormalAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month, List<Long> userIds);

    List<BusinessScoreDto> getCBEManagerNormalAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month, List<Long> userIds);

    List<V3UserAdjustScoreDto> getCBEUserAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month, @Param("groupIds") List<String> groupIds);

    List<V3UserManagerAdjustScoreDto> getCBEUserManagerAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month);

    List<AccountRepaymentAdjustUserScore> getNormalCbeRepaymentAdjustDetailsByGroupIds(@Param("year") Integer year, @Param("month") Integer month,
                                                                                       @Param("groupIds") List<String> groupIds, @Param("userIds") List<String> supervisorIdsNew);

}

