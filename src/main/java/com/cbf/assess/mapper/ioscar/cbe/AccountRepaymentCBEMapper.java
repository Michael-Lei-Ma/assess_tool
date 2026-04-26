package com.cbf.assess.mapper.ioscar.cbe;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.ioscar.AccountRepaymentUserScore;
import com.cbf.assess.dto.ioscar.BusinessGroupScoreDto;
import com.cbf.assess.dto.ioscar.BusinessScoreDto;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@DS("customer_cbe")
public interface AccountRepaymentCBEMapper {

    Integer getNormalRepaymentCount(@Param("startTime") String startTime, @Param("endTime") String endTime);

    BusinessScoreDto getNormalRepayment(@Param("startTime") String startTime, @Param("endTime") String endTime);

    List<BusinessScoreDto> getNormalRepaymentDetail(@Param("startTime") String startTime, @Param("endTime") String endTime, List<Long> userIds);

    List<AccountRepaymentUserScore> getNormalRepaymentDetails(@Param("startTime") String startTime, @Param("endTime") String endTime, List<Long> userIds);

    List<AccountRepaymentUserScore> getNormalRepaymentDetailsByGroupIds(@Param("startTime") String startTime, @Param("endTime")String endTime,
                                                                        @Param("groupIds") List<String> groupIds, @Param("userIds")List<String> supervisorIdsNew);

    BusinessGroupScoreDto getGroupRepaymentDetail(@Param("startTime") String startTime, @Param("endTime") String endTime,
                                                  List<String> groupIds, List<String> userIds);

    List<BusinessGroupScoreDto> getGroupObversionRepaymentDetail(@Param("startTime") String startTime, @Param("endTime") String endTime,
                                                        List<String> groupIds);

    List<BusinessGroupScoreDto> getObversionRepaymentDetail(@Param("startTime") String startTime, @Param("endTime") String endTime,
                                                                 List<String> groupIds);


}
