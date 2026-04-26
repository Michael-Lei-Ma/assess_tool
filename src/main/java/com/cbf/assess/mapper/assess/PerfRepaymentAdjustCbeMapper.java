package com.cbf.assess.mapper.assess;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.ioscar.V3UserManagerAdjustScoreDto;
import com.cbf.assess.dto.perf.PerfRepaymentAdjustDto;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@DS("assess")
public interface PerfRepaymentAdjustCbeMapper {

    Integer getNormalAdjustCount(@Param("year") Integer year, @Param("month") Integer month);

    BigDecimal getNormalAdjustTotalScore(@Param("year") Integer year, @Param("month") Integer month);

    List<PerfRepaymentAdjustDto> getNormalAdjustRepayments(@Param("year") Integer year, @Param("month") Integer month, List<Long> userIds);

    List<PerfRepaymentAdjustDto> getNormalAdjustRepaymentsByGroupIds(@Param("year") Integer year, @Param("month") Integer month,
                                                                     @Param("groupIds") List<String> groupIds, @Param("userIds")List<String> supervisorIdsNew);
    List<V3UserManagerAdjustScoreDto> getNormalAdjustRepaymentsByGroup(@Param("year") Integer year, @Param("month") Integer month);

}




