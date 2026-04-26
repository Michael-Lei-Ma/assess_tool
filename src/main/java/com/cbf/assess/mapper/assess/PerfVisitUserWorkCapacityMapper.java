package com.cbf.assess.mapper.assess;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.asses.VisitPerformanceReportQueryBo;
import org.apache.ibatis.annotations.Param;

@DS("assess")
public interface PerfVisitUserWorkCapacityMapper {

    Long totalCount(@Param("bo") VisitPerformanceReportQueryBo bo);

}




