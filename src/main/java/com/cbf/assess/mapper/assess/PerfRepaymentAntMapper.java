package com.cbf.assess.mapper.assess;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.perf.PerfRepaymentAntDto;
import com.cbf.assess.dto.perf.PerfRepaymentDto;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@DS("assess")
public interface PerfRepaymentAntMapper {

    Integer getRepaymentCount(@Param("year") Integer year, @Param("month") Integer month);

    PerfRepaymentAntDto getRepayment(@Param("year") Integer year, @Param("month") Integer month);

    List<PerfRepaymentDto> getNormalRepayments(@Param("year") Integer year, @Param("month") Integer month, List<Long> userIds);

    List<PerfRepaymentDto> getNormalRepaymentsByGroupIds(@Param("year") Integer year, @Param("month") Integer month,
                                                         @Param("groupIds") List<String> groupIds, @Param("userIds")List<String> supervisorIdsNew);

    List<PerfRepaymentDto> selectRepaymentScore(Integer year, Integer month, List<Long> userIds);
}




