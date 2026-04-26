package com.cbf.assess.mapper.ioscar.cbc;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.ioscar.AccountRepaymentAdjustUserScore;
import com.cbf.assess.dto.ioscar.BusinessScoreDto;
import com.cbf.assess.dto.ioscar.V3UserManagerAdjustScoreDto;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 *
 * @author hujl
 * CBC模块 业务侧调整分值
 */

@DS("customer_cbc")
public interface AccountRepaymentAdjustCBCMapper {

    List<BusinessScoreDto> getCBCNormalAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month, List<Long> userIds);

    Integer getCBCNormalAdjustCount(@Param("year")Integer year, @Param("month") Integer month);

    BigDecimal getCBCNormalAdjustTotalScore(@Param("year") Integer year, @Param("month") Integer month);

    List<AccountRepaymentAdjustUserScore> getNormalRepaymentAdjustDetailsByGroupIds(@Param("year") Integer year, @Param("month") Integer month,
                                                                                    @Param("groupIds")  List<String> groupIds,@Param("userIds")List<String> supervisorIdsNew);

    List<AccountRepaymentAdjustUserScore> getNormalRepaymentAdjustDetails(@Param("year") Integer year, @Param("month") Integer month,
                                                                          List<Long> userIds);

    List<V3UserManagerAdjustScoreDto> getCBCUserManagerAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month);
}
