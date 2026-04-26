package com.cbf.assess.service;


import com.cbf.assess.dto.RepaymentDateCompareForm;
import com.cbf.assess.model.ResponseInfo;

public interface AssessVerificationService {

    ResponseInfo getCBCRepaymentDateCompare(String year, String month);

    ResponseInfo getCBERepaymentDateCompare(String year,String month);

    ResponseInfo getANTRepaymentDateCompare(String year,String month);

    ResponseInfo saveRepaymentScore(String year,String month,String businessId);

    ResponseInfo saveRepaymentTotal(String year,String month,String businessId);

    void execJob(RepaymentDateCompareForm form);

    ResponseInfo saveUserCount(String year, String month, String businessId);

    ResponseInfo repaymentSumScore(String year, String month, String businessId, Integer orgRoleId);

    ResponseInfo repaymentDiffScoreDetail(String year, String month, String businessId, Integer orgRoleId,Long userId,Long groupId);

    ResponseInfo repaymentAdjustDiffScoreDetail(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId);

    ResponseInfo repaymentDiffExport(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId);

    ResponseInfo repaymentAdjustDiffExport(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId);

    void test();
}
