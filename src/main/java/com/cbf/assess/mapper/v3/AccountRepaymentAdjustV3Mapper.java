package com.cbf.assess.mapper.v3;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.ioscar.AccountRepaymentAdjustUserScore;
import com.cbf.assess.dto.ioscar.BusinessScoreDto;
import com.cbf.assess.dto.ioscar.V3UserAdjustScoreDto;
import com.cbf.assess.dto.ioscar.V3UserManagerAdjustScoreDto;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * @author zyy
 * @date 2023/11/3
 */

@DS("v3")
public interface AccountRepaymentAdjustV3Mapper {

//    Integer getCBCNormalAdjustCount(@Param("year") Integer year, @Param("month") Integer month);
//
//    Integer getCBENormalAdjustCount(@Param("year") Integer year, @Param("month") Integer month);
//
//    BigDecimal getCBCNormalAdjustTotalScore(@Param("year") Integer year, @Param("month") Integer month);
//
//    BigDecimal getCBENormalAdjustTotalScore(@Param("year") Integer year, @Param("month") Integer month);
//
//    List<BusinessScoreDto> getCBCNormalAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month, List<Long> userIds);
//
 //   List<BusinessScoreDto> getCBENormalAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month, List<Long> userIds);
//
   // List<V3UserAdjustScoreDto> getCBEUserAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month,@Param("groupIds") List<String> groupIds);
//
//    Integer getCBEUserAdjustScoreDetailCount(@Param("year") Integer year, @Param("month") Integer month);

   // List<V3UserManagerAdjustScoreDto> getCBEUserManagerAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month);
//
//    List<V3UserManagerAdjustScoreDto> getCBCUserManagerAdjustScoreDetail(@Param("year") Integer year, @Param("month") Integer month);

//    List<AccountRepaymentAdjustUserScore> getNormalRepaymentAdjustDetails(@Param("year") Integer year, @Param("month") Integer month,
//                                                                          List<Long> userIds);

//    List<AccountRepaymentAdjustUserScore> getNormalRepaymentAdjustDetailsByGroupIds(@Param("year") Integer year, @Param("month") Integer month,
//                                                                                    @Param("groupIds")  List<String> groupIds,@Param("userIds")List<String> supervisorIdsNew);

//    List<AccountRepaymentAdjustUserScore> getNormalCbeRepaymentAdjustDetails(@Param("year") Integer year, @Param("month") Integer month,
//                                                                             List<Long> userIds);

//    List<AccountRepaymentAdjustUserScore> getNormalCbeRepaymentAdjustDetailsByGroupIds(@Param("year") Integer year, @Param("month") Integer month,
//                                                                                       @Param("groupIds") List<String> groupIds, @Param("userIds")List<String> supervisorIdsNew);

}
