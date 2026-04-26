package com.cbf.assess.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.model.BAssessDataSum;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


@DS("master")
@Mapper
public interface BAssessDataSumMapper {

    List<BAssessDataSum>  selectBusinessScore(@Param("businessId")String businessId, @Param("year")String year,
                                              @Param("month")String month);

    BAssessDataSum findById(@Param("id")String id);

    int insert(BAssessDataSum bAssessDataSum);

    int update(BAssessDataSum bAssessDataSum);

}
