package com.cbf.assess.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.model.BAssessDiffData;
import org.apache.ibatis.annotations.Param;

import java.util.List;
@DS("master")
public interface BAssessDiffDataMapper {

    BAssessDiffData selectAssessDiffData(@Param("assessYear")Integer assessYear,
                                         @Param("assessMonth")Integer assessMonth,
                                         @Param("businessId")String businessId,
                                         @Param("userId")Long userId);

    void batchInsert(List<BAssessDiffData> list);

    BAssessDiffData getDiffDataByRepaymentId(@Param("repaymentId")Long id);

    List<BAssessDiffData> getDiffDataByRepaymentIds(@Param("repaymentIds")List<Long> ids);

    List<BAssessDiffData> getDiffDataByDateAndUser(@Param("assessYear")Integer assessYear,
                                                   @Param("assessMonth")Integer assessMonth,
                                                   @Param("businessId")String businessId,
                                                   @Param("userId")Long userId);

    List<BAssessDiffData> getDiffDataByDateAndGroup(@Param("assessYear")Integer assessYear,
                                                    @Param("assessMonth")Integer assessMonth,
                                                    @Param("businessId")String businessId,
                                                    @Param("groupIds") List<String> groupIds);

    void batchUpdate(List<BAssessDiffData> list);

    void updateDiffData(BAssessDiffData diffData);

    BAssessDiffData findDiffDataById(@Param("id")String id);
}
