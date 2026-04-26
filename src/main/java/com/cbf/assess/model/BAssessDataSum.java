package com.cbf.assess.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class BAssessDataSum implements Serializable {
    private String id;
    private Integer sumRepaymentCount;
    private Integer sumAdjustCount;
    private BigDecimal sumValidScore;
    private BigDecimal sumRepayScore;
    private BigDecimal sumVisitScore;
    private BigDecimal sumAdjustScore;
    private Integer sumActiveStaff;
    private Integer sumDimission;
    private Integer assessSumRepaymentCount;
    private Integer assessSumAdjustCount;
    private BigDecimal assessSumValidScore;
    private BigDecimal assessSumRepayScore;
    private BigDecimal assessSumVisitScore;
    private BigDecimal assessSumAdjustScore;
    private Integer assessSumActiveStaff;
    private Integer assessSumDimission;
    private Long businessId;
    private String year;
    private String month;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
}
