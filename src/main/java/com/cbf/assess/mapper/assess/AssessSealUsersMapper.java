package com.cbf.assess.mapper.assess;


import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.asses.AssessSealUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@DS("assess")
public interface AssessSealUsersMapper {

    Integer getJobUserQuantity(@Param("assessYear") Integer assessYear, @Param("assessMonth") Integer assessMonth, @Param("plate") Integer plate);

    Integer getQuitUserQuantity(@Param("assessYear") Integer assessYear, @Param("assessMonth") Integer assessMonth,
                                @Param("plate") Integer plate,@Param("quitStartDate") String quitStartDate, @Param("quitEndDate") String quitEndDate);

    List<AssessSealUser> getAssessUserList(@Param("assessYear") Integer assessYear, @Param("assessMonth") Integer assessMonth,
                                           @Param("plate") Integer plate, @Param("quitStartDate") String quitStartDate,
                                           @Param("quitEndDate") String quitEndDate, @Param("roleId") Integer roleId);
}




