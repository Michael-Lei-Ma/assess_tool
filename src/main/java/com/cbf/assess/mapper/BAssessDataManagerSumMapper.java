package com.cbf.assess.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.asses.BAssessDataSumDto;
import com.cbf.assess.model.BAssessDataManagerSum;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@DS("master")
public interface BAssessDataManagerSumMapper {
    void batchInsert(List<BAssessDataManagerSum> bAssessDataManagerSumList);

    List<BAssessDataManagerSum> selectByAssessDateAndBusinessId(@Param("assessYear")Integer assessYear,
                                                                   @Param("assessMonth")Integer assessMonth,
                                                                   @Param("businessId")String businessId);
    List<BAssessDataSumDto> getBAssessDataSumDtos(@Param("assessYear")Integer assessYear,
                                                  @Param("assessMonth")Integer assessMonth,
                                                  @Param("businessId")String businessId);
    void batchUpdate(List<BAssessDataManagerSum> bAssessDataManagerSumList);

    BAssessDataManagerSum selectByAssessDateAndBusinessIdAndUserId(@Param("assessYear")Integer assessYear,
                                                                   @Param("assessMonth")Integer assessMonth,
                                                                   @Param("businessId")String businessId,
                                                                   @Param("userId")Long userId);

    void updateAssessDataManagerSum(BAssessDataManagerSum assessData);

}
