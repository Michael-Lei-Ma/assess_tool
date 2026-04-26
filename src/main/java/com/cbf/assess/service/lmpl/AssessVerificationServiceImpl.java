package com.cbf.assess.service.lmpl;

import cn.hutool.http.HttpRequest;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.JSON;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.cbf.assess.dto.RepaymentDateCompareForm;
import com.cbf.assess.dto.asses.*;
import com.cbf.assess.dto.ioscar.*;
import com.cbf.assess.mapper.*;
import com.cbf.assess.mapper.assess.*;
import com.cbf.assess.mapper.ioscar.cbc.AccountRepaymentAdjustCBCMapper;
import com.cbf.assess.mapper.ioscar.cbe.AccountRepaymentAdjustCBEMapper;
import com.cbf.assess.model.*;
import com.cbf.assess.utils.*;
import com.cbf.assess.dto.asses.*;
import com.cbf.assess.dto.dataretrieval.NodeDateDto;
import com.cbf.assess.dto.ioscar.*;
import com.cbf.assess.dto.perf.PerfRepaymentAdjustDto;
import com.cbf.assess.dto.perf.PerfRepaymentAntDto;
import com.cbf.assess.dto.perf.PerfRepaymentCbeDto;
import com.cbf.assess.dto.perf.PerfRepaymentDto;
import com.cbf.assess.enums.BussinessTypeEnum;
import com.cbf.assess.mapper.*;
import com.cbf.assess.mapper.assess.*;
import com.cbf.assess.mapper.ioscar.ant.AccountRepaymentANTMapper;
import com.cbf.assess.mapper.ioscar.cbc.AccountRepaymentCBCMapper;
import com.cbf.assess.mapper.ioscar.cbe.AccountRepaymentCBEMapper;
import com.cbf.assess.mapper.ioscar.user.CbfUserMapper;
import com.cbf.assess.mapper.v3.AccountRepaymentAdjustV3Mapper;
import com.cbf.assess.mapper.v3.AccountRepaymentV3Mapper;
import com.cbf.assess.model.*;
import com.cbf.assess.service.AssessVerificationService;
import com.cbf.assess.service.FileUploadService;
import com.cbf.assess.service.UserCountFeeRateService;
import com.cbf.assess.utils.*;
import com.google.common.collect.Lists;
import com.thoughtworks.xstream.mapper.Mapper;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import com.alibaba.fastjson.JSONArray;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.stream.Collectors;

@DS("master")
@Slf4j
@Service
public class AssessVerificationServiceImpl implements AssessVerificationService {



    @Resource
    AccountRepaymentAdjustCBEMapper accountRepaymentAdjustCBEMapper;
    @Resource
    AccountRepaymentAdjustCBCMapper accountRepaymentAdjustCBCMapper;
    @Resource
    private AccountRepaymentCBCMapper accountRepaymentCBCMapper;
    @Resource
    private AccountRepaymentCBEMapper accountRepaymentCBEMapper;
    @Resource
    private AccountRepaymentANTMapper accountRepaymentANTMapper;
    @Resource
    private PerfRepaymentMapper perfRepaymentMapper;
    @Resource
    private PerfRepaymentAdjustMapper perfRepaymentAdjustMapper;
    @Resource
    private PerfRepaymentAntMapper perfRepaymentAntMapper;
    @Resource
    private PerfRepaymentAdjustAntMapper perfRepaymentAdjustAntMapper;
    @Resource
    private PerfRepaymentCbeMapper perfRepaymentCbeMapper;
    @Resource
    private PerfRepaymentAdjustCbeMapper perfRepaymentAdjustCbeMapper;
    @Resource
    private AssessSealUsersMapper assessSealUserMapper1;
    @Resource
    private CbfUserMapper cbfUserMapper;
    @Resource
    private BAssessDataSumMapper bAssessDataSumMapper;
    @Resource
    private BAssessDataCollectorSumMapper bAssessDataCollectorSumMapper;
    @Resource
    private BAssessDataSupervisorSumMapper bAssessDataSupervisorSumMapper;
    @Resource
    private BAssessDataManagerSumMapper bAssessDataManagerSumMapper;
    @Resource
    private CommissionOverviewCollectorMapper commissionOverviewCollectorMapper;
    @Resource
    private CommissionOverviewCollectorAntMapper commissionOverviewCollectorAntMapper;
    @Resource
    private CommissionOverviewCollectorCbeMapper commissionOverviewCollectorCbeMapper;
    @Resource
    private CommissionOverviewSupervisorCbeMapper commissionOverviewSupervisorCbeMapper;
    @Resource
    private CommissionOverviewSupervisorAntMapper commissionOverviewSupervisorAntMapper;
    @Resource
    private CommissionManageSummaryMapper commissionManageSummaryMapper;
    @Resource
    private CommissionManageSummaryCbeMapper commissionManageSummaryCbeMapper;
    @Resource
    private CommissionManageSummaryAntMapper commissionManageSummaryAntMapper;
    @Resource
    private UserCountFeeRateService userCountFeeRateService;
    @Resource
    private BAssessDiffDataMapper bAssessDiffDataMapper;
    @Resource
    private BAssessAdjustDiffDataMapper bAssessAdjustDiffDataMapper;
    @Resource
    private RedisTemplate<String, String> redisTemplate;
    @Resource
    private FileUploadService fileUploadService;

    private static final String seatApi = "http://globlegateway.icbf.group/assesssystem/seatScoreManage/getSeatScoreManageScoreSum";

    /**
     * 考核人员配置 返回所有组别
     */
    private static final String assessMemberConfApi = "http://globlegateway.icbf.group/assesssystem/assessEmployeeConfig/findAssessEmployeeSibGroup";

    /**
     * 考核人员配置 返回所有责任主管
     */
    private static final String assessMemberManageConfApi = "http://globlegateway.icbf.group/assesssystem/assessEmployeeConfig/findAssessConfigChargeUserId";

    /**
     * 查询考核人员配置组别对应的责任主管责任经理
     */
    private static final String assessEmployeeThisGroupDto = "http://globlegateway.icbf.group/assesssystem/assessEmployeeConfig/findAssessEmployeeThisGroupDto";

    /**
     * 查询员工、主管、经理对应坐席分值列
     */
    private static final String getSeatScoreManageByUserDtoMap = "http://globlegateway.icbf.group/assesssystem/seatScoreManage/getSeatScoreManageByUserDtoMap";


    public AssessVerificationServiceImpl(BAssessDiffDataMapper bAssessDiffDataMapper) {
        this.bAssessDiffDataMapper = bAssessDiffDataMapper;
    }


    /**
     * 对比考核库还款及调整与业务库数量
     */
    @Override
    public ResponseInfo getCBCRepaymentDateCompare(String year, String month) {
        List<BAssessDataSum> CBCAssessDataSums = bAssessDataSumMapper.selectBusinessScore(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCode(), year, month);
        CbcScoreDto cbcScoreDto = new CbcScoreDto();
        if (CBCAssessDataSums.size()>0) {
            BAssessDataSum CBCAssessDataSum = CBCAssessDataSums.get(0);
            cbcScoreDto.setAssessNormalRepaymentCount(CBCAssessDataSum.getAssessSumRepaymentCount() == null ? 0 : CBCAssessDataSum.getAssessSumRepaymentCount());
            cbcScoreDto.setAssessNormalAdjustCount(CBCAssessDataSum.getAssessSumAdjustCount() == null ? 0 : CBCAssessDataSum.getAssessSumAdjustCount());
            cbcScoreDto.setBusinessNormalRepaymentCount(CBCAssessDataSum.getSumRepaymentCount() == null ? 0 : CBCAssessDataSum.getSumRepaymentCount());
            cbcScoreDto.setBusinessNormalAdjustCount(CBCAssessDataSum.getSumAdjustCount() == null ? 0 : CBCAssessDataSum.getSumAdjustCount());
            cbcScoreDto.setSumValidScore(CBCAssessDataSum.getAssessSumValidScore() == null ? 0 : FormulaUtils.round(CBCAssessDataSum.getAssessSumValidScore(), 2));
            cbcScoreDto.setSumRepayScore(CBCAssessDataSum.getAssessSumRepayScore() == null ? 0 : FormulaUtils.round(CBCAssessDataSum.getAssessSumRepayScore(), 2));
            cbcScoreDto.setSumVisitScore(CBCAssessDataSum.getAssessSumVisitScore() == null ? 0 : FormulaUtils.round(CBCAssessDataSum.getAssessSumVisitScore(), 2));
            cbcScoreDto.setSumNormalValidScore(CBCAssessDataSum.getSumValidScore() == null ? 0 : FormulaUtils.round(CBCAssessDataSum.getSumValidScore(), 2));
            cbcScoreDto.setSumNormalRepayScore(CBCAssessDataSum.getSumRepayScore() == null ? 0 : FormulaUtils.round(CBCAssessDataSum.getSumRepayScore(), 2));
            cbcScoreDto.setSumNormalVisitScore(CBCAssessDataSum.getSumVisitScore() == null ? 0 : FormulaUtils.round(CBCAssessDataSum.getSumVisitScore(), 2));
            cbcScoreDto.setSumAdjustTotalScore(CBCAssessDataSum.getAssessSumAdjustScore() == null ? 0 : FormulaUtils.round(CBCAssessDataSum.getAssessSumAdjustScore(), 2));
            cbcScoreDto.setSumNormalAdjustTotalScore(CBCAssessDataSum.getSumAdjustScore() == null ? 0 : FormulaUtils.round(CBCAssessDataSum.getSumAdjustScore(), 2));
            cbcScoreDto.setSumActiveStaff(CBCAssessDataSum.getAssessSumActiveStaff() == null ? 0 : CBCAssessDataSum.getAssessSumActiveStaff());
            cbcScoreDto.setSumDimission(CBCAssessDataSum.getAssessSumDimission() == null ? 0 : CBCAssessDataSum.getAssessSumDimission());
            cbcScoreDto.setSumNormalActiveStaff(CBCAssessDataSum.getSumActiveStaff() == null ? 0 : CBCAssessDataSum.getSumActiveStaff());
            cbcScoreDto.setSumNormalDimission(CBCAssessDataSum.getSumDimission() == null ? 0 : CBCAssessDataSum.getSumDimission());
        }
        return new ResponseInfo(true, cbcScoreDto);
    }

    @Override
    public ResponseInfo getCBERepaymentDateCompare(String year, String month) {
        List<BAssessDataSum> CBEAssessDataSums = bAssessDataSumMapper.selectBusinessScore(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCode(), year, month);
        CbeScoreDto cbeScoreDto = new CbeScoreDto();
        if (CBEAssessDataSums.size()>0) {
            BAssessDataSum CBEAssessDataSum = CBEAssessDataSums.get(0);
            cbeScoreDto.setAssessNormalRepaymentCount(CBEAssessDataSum.getAssessSumRepaymentCount() == null ? 0 : CBEAssessDataSum.getAssessSumRepaymentCount());
            cbeScoreDto.setAssessNormalAdjustCount(CBEAssessDataSum.getAssessSumAdjustCount() == null ? 0 : CBEAssessDataSum.getAssessSumAdjustCount());
            cbeScoreDto.setBusinessNormalRepaymentCount(CBEAssessDataSum.getSumRepaymentCount() == null ? 0 : CBEAssessDataSum.getSumRepaymentCount());
            cbeScoreDto.setBusinessNormalAdjustCount(CBEAssessDataSum.getSumAdjustCount() == null ? 0 : CBEAssessDataSum.getSumAdjustCount());
            cbeScoreDto.setSumValidScore(CBEAssessDataSum.getAssessSumValidScore() == null ? 0 : FormulaUtils.round(CBEAssessDataSum.getAssessSumValidScore(), 2));
            cbeScoreDto.setSumRepayScore(CBEAssessDataSum.getAssessSumRepayScore() == null ? 0 : FormulaUtils.round(CBEAssessDataSum.getAssessSumRepayScore(), 2));
            cbeScoreDto.setSumNormalValidScore(CBEAssessDataSum.getSumValidScore() == null ? 0 : FormulaUtils.round(CBEAssessDataSum.getSumValidScore(), 2));
            cbeScoreDto.setSumNormalRepayScore(CBEAssessDataSum.getSumValidScore() == null ? 0 : FormulaUtils.round(CBEAssessDataSum.getSumValidScore(), 2));
            cbeScoreDto.setSumAdjustTotalScore(CBEAssessDataSum.getAssessSumAdjustScore() == null ? 0 : FormulaUtils.round(CBEAssessDataSum.getAssessSumAdjustScore(), 2));
            cbeScoreDto.setSumNormalAdjustTotalScore(CBEAssessDataSum.getSumAdjustScore() == null ? 0 : FormulaUtils.round(CBEAssessDataSum.getSumAdjustScore(), 2));
            cbeScoreDto.setSumActiveStaff(CBEAssessDataSum.getAssessSumActiveStaff() == null ? 0 : CBEAssessDataSum.getAssessSumActiveStaff());
            cbeScoreDto.setSumDimission(CBEAssessDataSum.getAssessSumDimission() == null ? 0 : CBEAssessDataSum.getAssessSumDimission());
            cbeScoreDto.setSumNormalActiveStaff(CBEAssessDataSum.getSumActiveStaff() == null ? 0 : CBEAssessDataSum.getSumActiveStaff());
            cbeScoreDto.setSumNormalDimission(CBEAssessDataSum.getSumDimission() == null ? 0 : CBEAssessDataSum.getSumDimission());
        }
        return new ResponseInfo(true, cbeScoreDto);
    }


    @Override
    public ResponseInfo getANTRepaymentDateCompare(String year, String month) {
        List<BAssessDataSum>  ANTAssessDataSums = bAssessDataSumMapper.selectBusinessScore(BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCode(), year, month);
        AntScoreDto antScoreDto = new AntScoreDto();
        if (ANTAssessDataSums.size()>0) {
            BAssessDataSum ANTAssessDataSum = ANTAssessDataSums.get(0);
            antScoreDto.setAssessNormalRepaymentCount(ANTAssessDataSum.getAssessSumRepaymentCount() == null ? 0 : ANTAssessDataSum.getAssessSumRepaymentCount());
            antScoreDto.setAssessNormalAdjustCount(ANTAssessDataSum.getAssessSumAdjustCount() == null ? 0 : ANTAssessDataSum.getAssessSumAdjustCount());
            antScoreDto.setBusinessNormalRepaymentCount(ANTAssessDataSum.getSumRepaymentCount() == null ? 0 : ANTAssessDataSum.getSumRepaymentCount());
            antScoreDto.setBusinessNormalAdjustCount(ANTAssessDataSum.getSumAdjustCount() == null ? 0 : ANTAssessDataSum.getSumAdjustCount());
            antScoreDto.setSumValidScore(ANTAssessDataSum.getAssessSumValidScore() == null ? 0 : FormulaUtils.round(ANTAssessDataSum.getAssessSumValidScore(), 2));
            antScoreDto.setSumRepayScore(ANTAssessDataSum.getAssessSumRepayScore() == null ? 0 : FormulaUtils.round(ANTAssessDataSum.getAssessSumRepayScore(), 2));
            antScoreDto.setSumNormalValidScore(ANTAssessDataSum.getSumValidScore() == null ? 0 : FormulaUtils.round(ANTAssessDataSum.getSumValidScore(), 2));
            antScoreDto.setSumNormalRepayScore(ANTAssessDataSum.getSumRepayScore() == null ? 0 : FormulaUtils.round(ANTAssessDataSum.getSumRepayScore(), 2));
            antScoreDto.setSumAdjustTotalScore(ANTAssessDataSum.getAssessSumAdjustScore() == null ? 0 : FormulaUtils.round(ANTAssessDataSum.getAssessSumAdjustScore(), 2));
            antScoreDto.setSumNormalAdjustTotalScore(ANTAssessDataSum.getSumAdjustScore() == null ? 0 : FormulaUtils.round(ANTAssessDataSum.getSumAdjustScore(), 2));
            antScoreDto.setSumActiveStaff(ANTAssessDataSum.getAssessSumActiveStaff() == null ? 0 : ANTAssessDataSum.getAssessSumActiveStaff());
            antScoreDto.setSumDimission(ANTAssessDataSum.getAssessSumDimission() == null ? 0 : ANTAssessDataSum.getAssessSumDimission());
            antScoreDto.setSumNormalActiveStaff(ANTAssessDataSum.getSumActiveStaff() == null ? 0 : ANTAssessDataSum.getSumActiveStaff());
            antScoreDto.setSumNormalDimission(ANTAssessDataSum.getSumDimission() == null ? 0 : ANTAssessDataSum.getSumDimission());
        }
        return new ResponseInfo(true, antScoreDto);
    }

    @Override
    public ResponseInfo saveRepaymentScore(String year, String month, String businessId) {
        try {
            NodeDateDto nodeDateDtoCbc = NodeDateUtils.getNodeDateDto(Integer.valueOf(year), Integer.valueOf(month), BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCodeInt());
            NodeDateDto nodeDateDtoCbe = NodeDateUtils.getNodeDateDto(Integer.valueOf(year), Integer.valueOf(month), BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCodeInt());
            NodeDateDto nodeDateDtoAnt = NodeDateUtils.getNodeDateDto(Integer.valueOf(year), Integer.valueOf(month), BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCodeInt());
            List<BAssessDataSum> bAssessDataSums = bAssessDataSumMapper.selectBusinessScore(businessId, year, month);
            BAssessDataSum bAssessDataSum = null;
            if(bAssessDataSums.size()>0){
                bAssessDataSum = bAssessDataSums.get(0);
            }
            if (bAssessDataSums == null) {
                bAssessDataSum = new BAssessDataSum();
                bAssessDataSum.setId(UUIDUtil.getUUID());
                bAssessDataSum.setBusinessId(Long.valueOf(businessId));
                bAssessDataSum.setYear(year);
                bAssessDataSum.setMonth(month);
                bAssessDataSum.setCreateTime(DateUtils.now());
            }
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCode())) {
                // CBC业务库分值
                BusinessScoreDto businessScoreDto = accountRepaymentCBCMapper.getNormalRepayment(nodeDateDtoCbc.getStartTime(), nodeDateDtoCbc.getEndTime());
                System.out.println("=== businessScoreDto=="+businessScoreDto.toString());
                BigDecimal normalVisitScore = accountRepaymentCBCMapper.getVisitScore(nodeDateDtoCbc.getStartTime(), nodeDateDtoCbc.getEndTime());
                System.out.println("=== normalVisitScore=="+normalVisitScore.toString());
                // CBC业务库调整分值
                BigDecimal CBCNormalAdjustTotalScore = accountRepaymentAdjustCBCMapper.getCBCNormalAdjustTotalScore(Integer.valueOf(year), Integer.valueOf(month));
                bAssessDataSum.setSumValidScore(businessScoreDto == null ? BigDecimal.ZERO : businessScoreDto.getSumValidScore());
                bAssessDataSum.setSumRepayScore(businessScoreDto == null ? BigDecimal.ZERO : businessScoreDto.getSumRepayScore());
                bAssessDataSum.setSumVisitScore(normalVisitScore == null ? BigDecimal.ZERO : normalVisitScore);
                bAssessDataSum.setSumAdjustScore(CBCNormalAdjustTotalScore == null ? BigDecimal.ZERO : CBCNormalAdjustTotalScore);
            }
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCode())) {
                // CBE业务库库分值
                BusinessScoreDto businessScoreDto = accountRepaymentCBEMapper.getNormalRepayment(nodeDateDtoCbe.getStartTime(), nodeDateDtoCbe.getEndTime());
                System.out.println("=== businessScoreDto=="+businessScoreDto.toString());
                // CBE业务库调整分值
                BigDecimal CBENormalAdjustTotalScore = accountRepaymentAdjustCBEMapper.getCBENormalAdjustTotalScore(Integer.valueOf(year), Integer.valueOf(month));
                bAssessDataSum.setSumValidScore(businessScoreDto == null ? BigDecimal.ZERO : businessScoreDto.getSumValidScore());
                bAssessDataSum.setSumRepayScore(businessScoreDto == null ? BigDecimal.ZERO : businessScoreDto.getSumRepayScore());
                bAssessDataSum.setSumVisitScore(BigDecimal.ZERO);
                bAssessDataSum.setSumAdjustScore(CBENormalAdjustTotalScore == null ? BigDecimal.ZERO : CBENormalAdjustTotalScore);
            }
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCode())) {
                // 蚂蚁业务库分值
                BusinessScoreDto accountRepaymentV3Dto = accountRepaymentANTMapper.getNormalRepayment(nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime());
                System.out.println("=== accountRepaymentV3Dto=="+accountRepaymentV3Dto.toString());
                // 蚂蚁业务库调整分值
                BigDecimal antNormalAdjustTotalScore = accountRepaymentANTMapper.getANTNormalAdjustTotalScore(Integer.valueOf(year), Integer.valueOf(month));
                bAssessDataSum.setSumValidScore(accountRepaymentV3Dto == null ? BigDecimal.ZERO : accountRepaymentV3Dto.getSumValidScore());
                bAssessDataSum.setSumRepayScore(accountRepaymentV3Dto == null ? BigDecimal.ZERO : accountRepaymentV3Dto.getSumRepayScore());
                bAssessDataSum.setSumVisitScore(BigDecimal.ZERO);
                bAssessDataSum.setSumAdjustScore(antNormalAdjustTotalScore == null ? BigDecimal.ZERO : antNormalAdjustTotalScore);
            }
            log.info("bAssessDataSum.getId()========",bAssessDataSum.getId());
            BAssessDataSum findBAssessDataSum = bAssessDataSumMapper.findById(bAssessDataSum.getId());
            if (findBAssessDataSum == null) {
                System.out.println("=== bAssessDataSumMapper.insert=="+bAssessDataSum.toString());
                bAssessDataSumMapper.insert(bAssessDataSum);
            } else {
                bAssessDataSumMapper.update(bAssessDataSum);
                log.info(" bAssessDataSumMapper.update========");
            }
            handleScoreDetail(Integer.valueOf(year), Integer.valueOf(month), nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, businessId);
        }catch (Exception e){
            log.info("====saveRepaymentScore===="+e.getMessage());
        }
        return new ResponseInfo(true, "分值明细存储成功，耗时");
    }


    @Override
    public ResponseInfo saveRepaymentTotal(String year, String month, String businessId) {
        try {
            NodeDateDto nodeDateDtoCbc = NodeDateUtils.getNodeDateDto(Integer.valueOf(year), Integer.valueOf(month), BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCodeInt());
            NodeDateDto nodeDateDtoCbe = NodeDateUtils.getNodeDateDto(Integer.valueOf(year), Integer.valueOf(month), BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCodeInt());
            NodeDateDto nodeDateDtoAnt = NodeDateUtils.getNodeDateDto(Integer.valueOf(year), Integer.valueOf(month), BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCodeInt());
            List<BAssessDataSum>  bAssessDataSums = bAssessDataSumMapper.selectBusinessScore(businessId, year, month);
            BAssessDataSum bAssessDataSum = null;
            log.info("===bAssessDataSums=="+bAssessDataSums.size());
            if(bAssessDataSums.size()>0){
                log.info("====bAssessDataSums.size()>0====");
                bAssessDataSum = bAssessDataSums.get(0);
            }
            String uuid = UUIDUtil.getUUID();
            if (bAssessDataSum == null) {
                log.info("====bAssessDataSum == null====");
                bAssessDataSum = new BAssessDataSum();
                bAssessDataSum.setId(uuid);
                bAssessDataSum.setBusinessId(Long.valueOf(businessId));
                bAssessDataSum.setYear(year);
                bAssessDataSum.setMonth(month);
                bAssessDataSum.setCreateTime(DateUtils.now());
            }
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCode())) {
                // 业务库CBC正常还款数
                Integer businessCbcNormalRepaymentCount = accountRepaymentCBCMapper.getNormalRepaymentCount(nodeDateDtoCbc.getStartTime(), nodeDateDtoCbc.getEndTime());
                // 业务库CBC正常还款调整数
                Integer businessCbcNormalAdjustCount = accountRepaymentAdjustCBCMapper.getCBCNormalAdjustCount(Integer.valueOf(year), Integer.valueOf(month));
                bAssessDataSum.setSumRepaymentCount(businessCbcNormalRepaymentCount == null ? 0 : businessCbcNormalRepaymentCount);
                bAssessDataSum.setSumAdjustCount(businessCbcNormalAdjustCount == null ? 0 : businessCbcNormalAdjustCount);
            }
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCode())) {
                // 业务库CBE正常还款数
                Integer businessCbeNormalRepaymentCount = accountRepaymentCBEMapper.getNormalRepaymentCount(nodeDateDtoCbe.getStartTime(), nodeDateDtoCbe.getEndTime());
                // 业务库CBE正常还款调整数
                Integer businessCbeNormalAdjustCount = accountRepaymentAdjustCBEMapper.getCBENormalAdjustCount(Integer.valueOf(year), Integer.valueOf(month));
                bAssessDataSum.setSumRepaymentCount(businessCbeNormalRepaymentCount == null ? 0 : businessCbeNormalRepaymentCount);
                bAssessDataSum.setSumAdjustCount(businessCbeNormalAdjustCount == null ? 0 : businessCbeNormalAdjustCount);
            }
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCode())) {
                // 业务库蚂蚁还款数
                Integer businessAntRepaymentCount = accountRepaymentANTMapper.getNormalRepaymentCount(nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime());
                // 业务库蚂蚁还款调整数
                Integer businessAntAdjustCount = accountRepaymentANTMapper.getAntNormalAdjustCount(Integer.valueOf(year), Integer.valueOf(month));
                bAssessDataSum.setSumRepaymentCount(businessAntRepaymentCount == null ? 0 : businessAntRepaymentCount);
                bAssessDataSum.setSumAdjustCount(businessAntAdjustCount == null ? 0 : businessAntAdjustCount);
            }
            log.info("=======bAssessDataSum.getId()======="+bAssessDataSum.getId());
            BAssessDataSum findBAssessDataSum = bAssessDataSumMapper.findById(bAssessDataSum.getId() == null ? uuid : bAssessDataSum.getId());
            if (findBAssessDataSum == null) {
                log.info("bAssessDataSum.getId() == null");
                bAssessDataSumMapper.insert(bAssessDataSum);
            } else {
                log.info(" bAssessDataSumMapper.update");
                bAssessDataSumMapper.update(bAssessDataSum);
            }
        }catch (Exception e){
            log.info("===saveRepaymentTotal==="+e.getMessage());
        }
        return new ResponseInfo(true, "还款条目数存储成功");
    }

    @Override
    public void execJob(RepaymentDateCompareForm form) {
        System.out.println("开始执行execJob");
        // 获取当前日期
        LocalDate currentDate = LocalDate.now();
        // 获取当前年份
        int year = currentDate.getYear();
        String formMonth = form.getMonth();
        int month;
        if(formMonth == null){
            month = currentDate.getMonthValue() - 1;
        }else{
            month = Integer.valueOf(formMonth);
        }
        // 计算上一考核月
        if (currentDate.getMonthValue() == 1) {
            month = 12;
            year = currentDate.getYear() - 1;
        }
        log.info("dang qian nian ===== "+year +"dang qianyue ===== "+month);
        List<BAssessDataSum> CBCAssessDataSums = bAssessDataSumMapper.selectBusinessScore(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCode(), String.valueOf(year), String.valueOf(month));
        NodeDateDto nodeDateDtoUser = NodeDateUtils.getNodeDateDto(year, month);
        BAssessDataSum CBCAssessDataSum = null;
        if (CBCAssessDataSums.size() > 0) {
            CBCAssessDataSum = CBCAssessDataSums.get(0);
        }
        if (CBCAssessDataSum != null) {
            // 考核库CBC正常还款数
            Integer assessCbcNormalRepaymentCount = perfRepaymentMapper.getNormalRepaymentCount(year, month);
            // 考核库CBC正常还款调整数
            Integer assessCbcNormalAdjustCount = perfRepaymentAdjustMapper.getNormalAdjustCount(year, month);
            // CBC考核库分值
            PerfRepaymentDto perfRepaymentDto = perfRepaymentMapper.getNormalRepayment(year, month);
            BigDecimal perfVisitScore = perfRepaymentMapper.getVisitScore(year, month);
            // CBC考核库调整分值
            BigDecimal CBCAdjustTotalScore = perfRepaymentAdjustMapper.getNormalAdjustTotalScore(year, month);
            CBCAssessDataSum.setAssessSumRepaymentCount(assessCbcNormalRepaymentCount);
            CBCAssessDataSum.setAssessSumAdjustCount(assessCbcNormalAdjustCount);
            if (perfRepaymentDto != null) {
                CBCAssessDataSum.setAssessSumRepayScore(perfRepaymentDto.getSumRepayScore());
                CBCAssessDataSum.setAssessSumValidScore(perfRepaymentDto.getSumValidScore());
                CBCAssessDataSum.setAssessSumVisitScore(perfVisitScore);
                CBCAssessDataSum.setAssessSumAdjustScore(CBCAdjustTotalScore);
                Integer jobCbcQuantity = assessSealUserMapper1.getJobUserQuantity(year, month, 1);
                Integer jobCbcQuitQuantity = assessSealUserMapper1.getQuitUserQuantity(year, month, 1, nodeDateDtoUser.getStartTime(), nodeDateDtoUser.getEndTime());
                CBCAssessDataSum.setAssessSumActiveStaff(jobCbcQuantity);
                CBCAssessDataSum.setAssessSumDimission(jobCbcQuitQuantity);
                int updateCount = bAssessDataSumMapper.update(CBCAssessDataSum);
            }
        }
        List<BAssessDataSum> CBEAssessDataSums = bAssessDataSumMapper.selectBusinessScore(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCode(), String.valueOf(year), String.valueOf(month));
        BAssessDataSum CBEAssessDataSum = null;
        if (CBEAssessDataSums.size() > 0) {
            CBEAssessDataSum = CBEAssessDataSums.get(0);
            // 考核库CBE正常还款数
            Integer assessCbeNormalRepaymentCount = perfRepaymentCbeMapper.getNormalRepaymentCount(year, month);
            // 考核库CBE正常还款调整数
            Integer assessCbeNormalAdjustCount = perfRepaymentAdjustCbeMapper.getNormalAdjustCount(year, month);
            // CBE考核库分值
            PerfRepaymentCbeDto perfRepaymentCbeDto = perfRepaymentCbeMapper.getNormalRepayment(year, month);
            // CBE考核库调整分值
            BigDecimal CBEAdjustTotalScore = perfRepaymentAdjustCbeMapper.getNormalAdjustTotalScore(year, month);
            CBEAssessDataSum.setAssessSumRepaymentCount(assessCbeNormalRepaymentCount);
            CBEAssessDataSum.setAssessSumAdjustCount(assessCbeNormalAdjustCount);
            CBEAssessDataSum.setAssessSumRepayScore(perfRepaymentCbeDto.getSumRepayScore());
            CBEAssessDataSum.setAssessSumValidScore(perfRepaymentCbeDto.getSumValidScore());
            CBEAssessDataSum.setAssessSumAdjustScore(CBEAdjustTotalScore);
            Integer jobCbeQuantity = assessSealUserMapper1.getJobUserQuantity(year, month, 2);
            Integer jobCbeQuitQuantity = assessSealUserMapper1.getQuitUserQuantity(year, month, 2, nodeDateDtoUser.getStartTime(), nodeDateDtoUser.getEndTime());
            CBEAssessDataSum.setAssessSumActiveStaff(jobCbeQuantity);
            CBEAssessDataSum.setAssessSumDimission(jobCbeQuitQuantity);
            bAssessDataSumMapper.update(CBEAssessDataSum);
        }
        List<BAssessDataSum> ANTAssessDataSums = bAssessDataSumMapper.selectBusinessScore(BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCode(), String.valueOf(year), String.valueOf(month));
        BAssessDataSum ANTAssessDataSum = null;
        if (ANTAssessDataSums.size() > 0) {
            ANTAssessDataSum = ANTAssessDataSums.get(0);
            // 考核库蚂蚁还款数
            Integer assessAntRepaymentCount = perfRepaymentAntMapper.getRepaymentCount(year, month);
            // 考核库蚂蚁还款调整数
            Integer assessAntAdjustCount = perfRepaymentAdjustAntMapper.getAdjustCount(year, month);
            // 蚂蚁考核库分值
            PerfRepaymentAntDto perfRepaymentAntDto = perfRepaymentAntMapper.getRepayment(year, month);
            // 蚂蚁考核库调整分值
            BigDecimal AntAdjustTotalScore = perfRepaymentAdjustAntMapper.getAdjustTotalScore(year, month);
            Integer jobAntQuantity = assessSealUserMapper1.getJobUserQuantity(year, month, 3);
            Integer jobAntQuitQuantity = assessSealUserMapper1.getQuitUserQuantity(year, month, 3, nodeDateDtoUser.getStartTime(), nodeDateDtoUser.getEndTime());
            ANTAssessDataSum.setAssessSumRepaymentCount(assessAntRepaymentCount);
            ANTAssessDataSum.setAssessSumAdjustCount(assessAntAdjustCount);
            ANTAssessDataSum.setAssessSumRepayScore(perfRepaymentAntDto.getSumRepayScore());
            ANTAssessDataSum.setAssessSumValidScore(perfRepaymentAntDto.getSumValidScore());
            ANTAssessDataSum.setAssessSumAdjustScore(AntAdjustTotalScore);
            ANTAssessDataSum.setAssessSumActiveStaff(jobAntQuantity);
            ANTAssessDataSum.setAssessSumDimission(jobAntQuitQuantity);
            bAssessDataSumMapper.update(ANTAssessDataSum);
        }
    }

    private void handleScoreDetail(Integer year, Integer month, NodeDateDto nodeDateDtoCbc, NodeDateDto nodeDateDtoCbe,
                                   NodeDateDto nodeDateDtoAnt, String businessId) {
        // 获取考核人员配置  返回对应组id  经理
        String requestManageResult = getAssessMemberConf(year, month, businessId, "43");
        // 获取考核人员配置  返回主管对应组id 主管
        String requestSupervisorResult = getAssessMemberConf(year, month, businessId, "44");
        // 获取考核人员配置  返回对应考核月的经理id
        List<String> managerIds = getAssessManageMemberConf(year, month, businessId, "43");
        // 获取考核人员配置  返回对应考核月的主管id
        List<String> supervisorIds = getAssessManageMemberConf(year, month, businessId, "44");
        // 查询催收员
        List<BAssessDataCollectorSum> bAssessDataCollectorSumList = bAssessDataCollectorSumMapper.selectByAssessDateAndBusinessId(year, month, businessId);
        // 查询主管
        List<BAssessDataSupervisorSum> bAssessDataSupervisorSumList = bAssessDataSupervisorSumMapper.selectByAssessDateAndBusinessId(year, month, businessId);
        // 查询经理
        List<BAssessDataManagerSum> bAssessDataManagerSumList = bAssessDataManagerSumMapper.selectByAssessDateAndBusinessId(year, month, businessId);
        //CBC 模块
        try {
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCode())) {
                ExecutorService executorService = Executors.newSingleThreadExecutor();
                executorService.submit(() -> {
                    if (bAssessDataCollectorSumList.size() > 0) {
                        try {
                            List<Long> userIds = bAssessDataCollectorSumList.stream().map(BAssessDataCollectorSum::getUserId).collect(Collectors.toList());
                            // 催收员考核侧分值
                            List<CommissionOverviewCollectorDto> asseslist = commissionOverviewCollectorMapper.selectUserScoreByAssesDate(year, month, userIds);
                            Map<Long, CommissionOverviewCollectorDto> assesMap = asseslist.stream().collect(Collectors.toMap(CommissionOverviewCollectorDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            // 催收员业务侧电催分值
                            List<BusinessScoreDto> businessRepayScoreDtos = accountRepaymentCBCMapper.getNormalRepaymentDetail(nodeDateDtoCbc.getStartTime(), nodeDateDtoCbc.getEndTime(), userIds);
                            log.info("===businessRepayScoreDtos==="+businessRepayScoreDtos.size()+"===businessRepayScoreDtos.get(0)=="+businessRepayScoreDtos.get(0).toString());
                            Map<Long, BusinessScoreDto> busRepayMap = businessRepayScoreDtos.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            // 催收员业务侧外访分值
                            List<BusinessScoreDto> businessVisitScoreDtos = accountRepaymentCBCMapper.getVisitScoreDetail(nodeDateDtoCbc.getStartTime(), nodeDateDtoCbc.getEndTime(), userIds);
                            Map<Long, BusinessScoreDto> busVisitMap = businessVisitScoreDtos.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            // 催收员业务侧调整分值
                            List<BusinessScoreDto> businessAdjustScoreDtos = accountRepaymentAdjustCBCMapper.getCBCNormalAdjustScoreDetail(year, month, userIds);
                            Map<Long, BusinessScoreDto> busAdjustMap = businessAdjustScoreDtos.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            for (BAssessDataCollectorSum sumDto : bAssessDataCollectorSumList) {
                                Long userId = sumDto.getUserId();
                                CommissionOverviewCollectorDto overviewCollectordto = assesMap.getOrDefault(userId, null);
                                BigDecimal assessRepayScore = BigDecimal.ZERO;
                                BigDecimal assessAdjustScore = BigDecimal.ZERO;
                                if (overviewCollectordto != null) {
                                    assessRepayScore = overviewCollectordto.getTelScore();
                                    assessAdjustScore = overviewCollectordto.getAdjustScore();
                                }
                                BigDecimal repayScore = BigDecimal.ZERO;
                                BigDecimal adjustScore = BigDecimal.ZERO;
                                BusinessScoreDto busRepayDto = busRepayMap.getOrDefault(userId, null);
                                BusinessScoreDto busVisitDto = busVisitMap.getOrDefault(userId, null);
                                BusinessScoreDto busAdjustDto = busAdjustMap.getOrDefault(userId, null);
                                if (busRepayDto != null) {
                                    repayScore = FormulaUtils.calcAdd(busRepayDto.getSumRepayScore()  == null ? BigDecimal.ZERO : busRepayDto.getSumRepayScore()  , repayScore);
                                }
                                if (busVisitDto != null) {
                                    repayScore = FormulaUtils.calcAdd(busVisitDto.getSumVisitScore() == null ? BigDecimal.ZERO : busVisitDto.getSumVisitScore() , repayScore);
                                }
                                if (busAdjustDto != null) {
                                    adjustScore = FormulaUtils.calcAdd(busAdjustDto.getSumAdjustSum() == null ? BigDecimal.ZERO : busAdjustDto.getSumAdjustSum() , adjustScore);
                                }
                                sumDto.setAssessSumRepayScore(assessRepayScore);
                                sumDto.setAssessSumAdjustScore(assessAdjustScore);
                                sumDto.setSumRepayScore(repayScore);
                                sumDto.setSumAdjustScore(adjustScore);
                                sumDto.setRepayDiffScore(FormulaUtils.calcSub(repayScore, assessRepayScore));
                                sumDto.setAdjustDiffScore(FormulaUtils.calcSub(adjustScore, assessAdjustScore));
                                BigDecimal roundRepayScore = FormulaUtils.roundBigDecimal(repayScore, 2);
                                BigDecimal roundAssessRepayScore = FormulaUtils.roundBigDecimal(assessRepayScore, 2);
                                BigDecimal roundAdjustScore = FormulaUtils.roundBigDecimal(adjustScore, 2);
                                BigDecimal roundAssessAdjustScore = FormulaUtils.roundBigDecimal(assessAdjustScore, 2);
                                BigDecimal repayDiffScore = FormulaUtils.calcSub(roundRepayScore, roundAssessRepayScore);
                                sumDto.setRepayDiffScore(repayDiffScore);
                                BigDecimal adjustDiffScore = FormulaUtils.calcSub(adjustScore, roundAssessAdjustScore);
                                sumDto.setAdjustDiffScore(adjustDiffScore);
                                log.info("====sumDto===="+sumDto.toString());
                                saveUserRepayDiffScore(roundRepayScore, roundAssessRepayScore, year, month, businessId, nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, userId);
                                saveUserAdjustDiffScore(roundAdjustScore, roundAssessAdjustScore, year, month, businessId, userId);
                            }
                            bAssessDataCollectorSumList.forEach(bassess->{
                                log.info("CBC xiugai cuishouyuan");
                                bAssessDataCollectorSumMapper.updateAssess(bassess);
                            });
                            // bAssessDataCollectorSumMapper.batchUpdate(bAssessDataCollectorSumList);
                        }catch (Exception e){
                            log.info("====CBC cuishouyuan===="+e.getMessage());
                        }

                    }
                    if (bAssessDataManagerSumList.size() > 0) {
                     try {
                     List<Long> userIds = bAssessDataManagerSumList.stream().map(BAssessDataManagerSum::getUserId).collect(Collectors.toList());
                     // 考核库分值信息
                     List<CommissionManageSummaryDto> asseslist = commissionManageSummaryMapper.selectUserScoreByAssesDate(year, month, userIds);
                     Map<Long, CommissionManageSummaryDto> assesMap = asseslist.stream().collect(Collectors.toMap(CommissionManageSummaryDto::getUserId, Function.identity(), (k1, k2) -> k1));
                     BigDecimal assessObversionScore = BigDecimal.ZERO;
                     BigDecimal assessObversionAdjustScore = BigDecimal.ZERO;
                     List<V3UserManagerAdjustScoreDto> v3UserManagerAdjustScoreDtoList = accountRepaymentAdjustCBCMapper.getCBCUserManagerAdjustScoreDetail(year, month);
                     // 查询考核侧折算比例表
                     List<UserCountFeeRateDto> assUserCountFeeRates = userCountFeeRateService.getAssessUserCountFeeRates();
                     // 查询业务侧折算比例表
                     List<UserCountFeeRateDto> busUserCountFeeRates = userCountFeeRateService.getBusUserCountFeeRates();
                     for (BAssessDataManagerSum sumDto : bAssessDataManagerSumList) {
                     Long userId = sumDto.getUserId();
                     List<String> groupIds = getAssessGroupIds(requestManageResult, userId);
                     CommissionManageSummaryDto summaryDto = assesMap.getOrDefault(userId, null);
                     if (summaryDto != null) {
                     assessObversionScore = summaryDto.getObversionScore();
                     assessObversionAdjustScore = summaryDto.getObversionAdjustScore();
                     }
                     sumDto.setAssessObversionScore(assessObversionScore);
                     sumDto.setAssessObversionAdjustScore(assessObversionAdjustScore);
                     List<BusinessGroupScoreDto> busRepayScoreDto = new ArrayList<>();
                     BigDecimal obversionScore = BigDecimal.ZERO;
                     //折算分值 -------------
                     BigDecimal obversionAdjustScore = BigDecimal.ZERO;
                     AdjustObversionScoreDto adjustObversionScoreDto = new AdjustObversionScoreDto();
                     if (groupIds.size() > 0) {
                     busRepayScoreDto = accountRepaymentCBCMapper.getGroupObversionRepaymentDetail(nodeDateDtoCbc.getStartTime(), nodeDateDtoCbc.getEndTime(), groupIds);
                     adjustObversionScoreDto = handleManagerAdjustObversionGroupScore(year, month, userId, businessId, managerIds, busUserCountFeeRates, v3UserManagerAdjustScoreDtoList, groupIds);
                     obversionAdjustScore = adjustObversionScoreDto.getAdjustObversionScore();
                     }
                     for (BusinessGroupScoreDto businessGroupScoreDto : busRepayScoreDto) {
                     if(businessGroupScoreDto != null){
                     BigDecimal validScore = businessGroupScoreDto.getValidScore();
                     obversionScore = FormulaUtils.calcAdd(obversionScore, validScore == null ? BigDecimal.ZERO : validScore  );
                     }

                     }
                     sumDto.setObversionScore(obversionScore);
                     sumDto.setObversionAdjustScore(obversionAdjustScore);
                     sumDto.setObversionDiffScore(FormulaUtils.calcSub(obversionScore, sumDto.getAssessObversionScore() == null ? BigDecimal.ZERO : sumDto.getAssessObversionScore()));
                     BigDecimal roundObversionScore = FormulaUtils.roundBigDecimal(obversionScore, 2);
                     BigDecimal roundAssessObversionScore = FormulaUtils.roundBigDecimal(assessObversionScore, 2);
                     // 存储折算后分值明细
                     handleAssessDiffObversionScore(year, month, groupIds, businessId, nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, roundObversionScore, roundAssessObversionScore, assUserCountFeeRates, busUserCountFeeRates);
                     sumDto.setObversionDiffAdjustScore(FormulaUtils.calcSub(obversionAdjustScore, assessObversionAdjustScore));
                     BigDecimal roundAdjustObversionScore = FormulaUtils.roundBigDecimal(obversionAdjustScore, 2);
                     BigDecimal roundAssessAdjustObversionScore = FormulaUtils.roundBigDecimal(assessObversionAdjustScore, 2);
                     saveUserAdjustObversionDiffScore(groupIds, roundAdjustObversionScore, roundAssessAdjustObversionScore, year, month, businessId, adjustObversionScoreDto.getNewAdjustScoreList(), busUserCountFeeRates);
                     }
                     bAssessDataManagerSumList.forEach(assessData->{
                     log.info("=====assessData===="+assessData.toString());
                     bAssessDataManagerSumMapper.updateAssessDataManagerSum(assessData);
                     });
                     // bAssessDataManagerSumMapper.batchUpdate(bAssessDataManagerSumList);
                     }catch (Exception exception){
                     log.info("====CBC===="+exception.getMessage());
                     }

                     }
                });
                executorService.shutdown();
            }
        }catch (Exception e){
            log.info("==CBC mokuai==="+e.getMessage());
        }
        // 华睿信
        try {
            //华睿信
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCode())) {
                ExecutorService executorService = Executors.newSingleThreadExecutor();
                executorService.submit(() -> {
                    if (bAssessDataCollectorSumList.size() > 0) {
                        List<Long> userIds = bAssessDataCollectorSumList.stream().map(BAssessDataCollectorSum::getUserId).collect(Collectors.toList());
                        String groupSeatResult = getSeatScoreManageByUserDtoMap(year, month, businessId, userIds);
                        // 催收员考核侧分值
                        List<CommissionOverviewCollectorDto> asseslist = commissionOverviewCollectorCbeMapper.selectUserScoreByAssesDate(year, month, userIds);
                        List<BusinessScoreDto> businessRepayScoreDtos = accountRepaymentCBEMapper.getNormalRepaymentDetail(nodeDateDtoCbe.getStartTime(),nodeDateDtoCbe.getEndTime(), userIds);
                        List<BusinessScoreDto> businessAdjustScoreDtos = accountRepaymentAdjustCBEMapper.getCBENormalAdjustScoreDetail(year, month, userIds);
                        for (BAssessDataCollectorSum sumDto : bAssessDataCollectorSumList) {
                            Map<Long, CommissionOverviewCollectorDto> assesMap = asseslist.stream()
                                    .collect(Collectors.toMap(CommissionOverviewCollectorDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            Long userId = sumDto.getUserId();
                            CommissionOverviewCollectorDto overviewCollectordto = assesMap.getOrDefault(userId, null);
                            if (overviewCollectordto != null) {
                                sumDto.setAssessSumRepayScore(overviewCollectordto.getTelScore() == null ? BigDecimal.ZERO : overviewCollectordto.getTelScore());
                                sumDto.setAssessSumAdjustScore(overviewCollectordto.getAdjustScore() == null ? BigDecimal.ZERO : overviewCollectordto.getAdjustScore());
                            }
                            // 催收员业务侧电催分值
                            Map<Long, BusinessScoreDto> busRepayMap = businessRepayScoreDtos.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            // 催收员业务侧调整分值
                            Map<Long, BusinessScoreDto> busAdjustMap = businessAdjustScoreDtos.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            BigDecimal repayScore = BigDecimal.ZERO;
                            BigDecimal adjustScore = BigDecimal.ZERO;
                            BusinessScoreDto busRepayDto = busRepayMap.getOrDefault(sumDto.getUserId(), null);
                            BusinessScoreDto busAdjustDto = busAdjustMap.getOrDefault(userId, null);
                            if (busRepayDto != null) {
                                repayScore = FormulaUtils.calcAdd(busRepayDto.getSumRepayScore()  == null ? BigDecimal.ZERO : busRepayDto.getSumRepayScore()  , repayScore);
                            }
                            if (busAdjustDto != null) {
                                adjustScore = FormulaUtils.calcAdd(busAdjustDto.getSumAdjustSum() == null ? BigDecimal.ZERO : busAdjustDto.getSumAdjustSum() , adjustScore);
                            }
                            BigDecimal seatScore = getPersonalSeatResult(groupSeatResult, String.valueOf(userId));
                            sumDto.setSumRepayScore(FormulaUtils.calcAdd(repayScore, seatScore == null ? BigDecimal.ZERO : seatScore));
                            sumDto.setSumAdjustScore(adjustScore);
                            sumDto.setRepayDiffScore(FormulaUtils.calcSub(sumDto.getSumRepayScore(), sumDto.getAssessSumRepayScore()));
                            sumDto.setAdjustDiffScore(FormulaUtils.calcSub(adjustScore, sumDto.getAssessSumAdjustScore()));
                            BigDecimal roundRepayScore = FormulaUtils.roundBigDecimal(repayScore, 2);
                            BigDecimal roundAssessRepayScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumRepayScore(), 2);
                            BigDecimal roundAdjustScore = FormulaUtils.roundBigDecimal(adjustScore, 2);
                            BigDecimal roundAssessAdjustScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumAdjustScore(), 2);
                            BigDecimal adjustDiffScore = FormulaUtils.calcSub(adjustScore, roundAssessAdjustScore);
                            sumDto.setAdjustDiffScore(adjustDiffScore);
                            saveUserRepayDiffScore(roundRepayScore, roundAssessRepayScore, year, month, businessId, nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, userId);
                            saveUserAdjustDiffScore(roundAdjustScore, roundAssessAdjustScore, year, month, businessId, userId);
                        }
                        try {
                            bAssessDataCollectorSumList.forEach(assessData->{
                                log.info("hua rui xin bAssessDataManagerSumList");
                                bAssessDataCollectorSumMapper.updateAssess(assessData);
                            });
                        }catch (Exception e){
                            log.info("==========Exception========"+e.getMessage());
                        }
                    }
                    if (bAssessDataSupervisorSumList.size() > 0) {
                        List<Long> userIds = bAssessDataSupervisorSumList.stream().map(BAssessDataSupervisorSum::getUserId).collect(Collectors.toList());
                        String groupSeatResult = getSeatScoreManageByUserDtoMap(year, month, businessId, userIds);
                        // 催收主管考核侧分值
                        List<CommissionOverviewSupervisorDto> asseslist = commissionOverviewSupervisorCbeMapper.selectUserScoreByAssesDate(year, month, userIds);
                        Map<Long, CommissionOverviewSupervisorDto> assesMap = asseslist.stream().collect(Collectors.toMap(CommissionOverviewSupervisorDto::getUserId, Function.identity(), (k1, k2) -> k1));
                        // 催收主管业务侧个人分值
                        List<BusinessScoreDto> busRepayScoreDto = accountRepaymentCBEMapper.getNormalRepaymentDetail(nodeDateDtoCbe.getStartTime(),
                                nodeDateDtoCbe.getEndTime(), userIds);
                        List<BusinessScoreDto> busAdjustScoreDto = accountRepaymentAdjustCBEMapper.getCBEManagerNormalAdjustScoreDetail(year, month, userIds);
                        //List<BusinessScoreDto> busAdjustScoreDto = accountRepaymentAdjustV3Mapper.getCBENormalAdjustScoreDetail(year, month, userIds);
                        // 业务侧 个人电催分值
                        Map<Long, BusinessScoreDto> busRepayMap = busRepayScoreDto.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                        // 业务侧 个人调整分值
                        Map<Long, BusinessScoreDto> busAdjustMap = busAdjustScoreDto.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                        for (BAssessDataSupervisorSum sumDto : bAssessDataSupervisorSumList) {
                            Long userId = sumDto.getUserId();
                            CommissionOverviewSupervisorDto overviewSupervisorDto = assesMap.getOrDefault(userId, null);
                            if (overviewSupervisorDto != null) {
                                // 考核侧 个人电催分值 个人调整分值  团队电催分值 团队调整分值
                                sumDto.setAssessSumRepayScore(overviewSupervisorDto.getIndividualTelScore());
                                sumDto.setAssessSumAdjustScore(overviewSupervisorDto.getIndividualAdjustScore());
                                sumDto.setAssessSumGroupRepayScore(overviewSupervisorDto.getTeamTelScore());
                                sumDto.setAssessSumGroupAdjustScore(overviewSupervisorDto.getTeamAdjustScore());
                            }
                            BigDecimal repayScore = BigDecimal.ZERO;
                            BigDecimal adjustScore = BigDecimal.ZERO;
                            BusinessScoreDto busRepayDto = busRepayMap.getOrDefault(userId, null);
                            BusinessScoreDto busAdjustDto = busAdjustMap.getOrDefault(userId, null);
                            if (busRepayDto != null) {
                                repayScore = FormulaUtils.calcAdd(busRepayDto.getSumRepayScore()  == null ? BigDecimal.ZERO : busRepayDto.getSumRepayScore()  , repayScore);
                            }
                            if (busAdjustDto != null) {
                                adjustScore = FormulaUtils.calcAdd(busAdjustDto.getSumAdjustSum() == null ? BigDecimal.ZERO : busAdjustDto.getSumAdjustSum() , adjustScore);
                            }
                            BigDecimal seatScore = getPersonalSeatResult(groupSeatResult, String.valueOf(userId));
                            sumDto.setSumRepayScore(FormulaUtils.calcAdd(repayScore, seatScore == null ? BigDecimal.ZERO : seatScore));
                            sumDto.setSumAdjustScore(adjustScore);
                            BigDecimal sumGroupRepayScore = handleCBESuperVisorGroupScore(userId, groupSeatResult, nodeDateDtoCbe.getStartTime(),
                                    nodeDateDtoCbe.getEndTime(), requestSupervisorResult, supervisorIds);
                            // 业务侧 团队电催分值
                            sumDto.setSumGroupRepayScore(sumGroupRepayScore);
                            BigDecimal groupAdjustScore = handleCBESuperVisorAdjustGroupScore(year, month, userId, businessId, requestSupervisorResult, supervisorIds);
                            // 业务侧 团队调整分值
                            sumDto.setSumGroupAdjustScore(groupAdjustScore);
                            sumDto.setRepayDiffScore(FormulaUtils.calcSub(sumDto.getSumRepayScore(), sumDto.getAssessSumRepayScore()));
                            sumDto.setAdjustDiffScore(FormulaUtils.calcSub(sumDto.getSumAdjustScore(), sumDto.getAssessSumAdjustScore()));
                            sumDto.setGroupRepayDiffScore(FormulaUtils.calcSub(sumGroupRepayScore, sumDto.getAssessSumGroupRepayScore()));
                            sumDto.setGroupAdjustDiffScore(FormulaUtils.calcSub(groupAdjustScore, sumDto.getAssessSumGroupAdjustScore()));
                            BigDecimal roundGroupRepayScore = FormulaUtils.roundBigDecimal(sumGroupRepayScore, 2);
                            BigDecimal roundGroupAssessRepayScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumGroupRepayScore(), 2);
                            BigDecimal roundGroupAdjustScore = FormulaUtils.roundBigDecimal(groupAdjustScore, 2);
                            BigDecimal roundGroupAssessAdjustScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumGroupAdjustScore(), 2);
                            // 存储团队差异明细
                            saveUserSupervisorRepayDiffScore(requestSupervisorResult, roundGroupRepayScore, roundGroupAssessRepayScore, year, month, businessId,
                                    nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, userId, supervisorIds);
                            saveUserSupervisorAdjustRepayDiffScore(requestSupervisorResult, roundGroupAdjustScore, roundGroupAssessAdjustScore, year, month, businessId,
                                    userId, supervisorIds);

                        }
                        if (bAssessDataSupervisorSumList.size()>0){
                            bAssessDataSupervisorSumList.forEach(supervisor->{
                                bAssessDataSupervisorSumMapper.updateSupervisor(supervisor);
                            });
                        }
                        //bAssessDataSupervisorSumMapper.batchUpdate(bAssessDataSupervisorSumList);
                    }
                    if (bAssessDataManagerSumList.size() > 0) {
                        int flag = 0;
                        log.info("bAssessDataManagerSumList.size()>0"+bAssessDataManagerSumList.size());
                        List<Long> userIds = bAssessDataManagerSumList.stream().map(BAssessDataManagerSum::getUserId).collect(Collectors.toList());
                        String result = getSeatScoreManageByUserDtoMap(year, month, businessId, userIds);
                        // 考核库分值信息
                        List<CommissionManageSummaryDto> asseslist = commissionManageSummaryCbeMapper.selectUserScoreByAssesDate(year, month, userIds);
                        Map<Long, CommissionManageSummaryDto> assesMap = asseslist.stream().collect(Collectors.toMap(CommissionManageSummaryDto::getUserId, Function.identity(), (k1, k2) -> k1));

                        List<V3UserManagerAdjustScoreDto> v3UserManagerAdjustScoreDtoList = accountRepaymentAdjustCBEMapper.getCBEUserManagerAdjustScoreDetail(year, month);
                        // 查询考核侧折算比例表
                        List<UserCountFeeRateDto> assUserCountFeeRates = userCountFeeRateService.getAssessUserCountFeeRates();
                        // 查询业务侧折算比例表
                        List<UserCountFeeRateDto> busUserCountFeeRates = userCountFeeRateService.getBusUserCountFeeRates();
                        for (BAssessDataManagerSum sumDto : bAssessDataManagerSumList) {
                            log.info("===flag==="+ ++flag);
                            Long userId = sumDto.getUserId();
                            // 考核库折算分值 折算调整分值
                            BigDecimal assessObversionScore = BigDecimal.ZERO;
                            BigDecimal assessObversionAdjustScore = BigDecimal.ZERO;
                            CommissionManageSummaryDto overviewSupervisorDto = assesMap.getOrDefault(userId, null);
                            if (overviewSupervisorDto != null) {
                                assessObversionScore = overviewSupervisorDto.getObversionScore();
                                assessObversionAdjustScore = overviewSupervisorDto.getObversionAdjustScore();
                            }
                            sumDto.setAssessObversionScore(assessObversionScore);
                            sumDto.setAssessObversionAdjustScore(assessObversionAdjustScore);
                            log.info("=========sumDto========"+sumDto.toString());
                            List<String> groupIds = getAssessGroupIds(requestManageResult, userId);
                            List<BusinessGroupScoreDto> busRepayScoreDto = new ArrayList<>();
                            BigDecimal obversionScore = BigDecimal.ZERO;
                            BigDecimal obversionAdjustScore = BigDecimal.ZERO;
                            AdjustObversionScoreDto adjustObversionScoreDto = new AdjustObversionScoreDto();
                            if (groupIds.size() > 0) {
                                busRepayScoreDto = accountRepaymentCBEMapper.getGroupObversionRepaymentDetail(nodeDateDtoCbe.getStartTime(), nodeDateDtoCbe.getEndTime(), groupIds);
                                adjustObversionScoreDto = handleManagerAdjustObversionGroupScore(year, month, userId, businessId, managerIds, busUserCountFeeRates, v3UserManagerAdjustScoreDtoList, groupIds);
                                obversionAdjustScore = adjustObversionScoreDto.getAdjustObversionScore();
                            }
                            for (BusinessGroupScoreDto businessGroupScoreDto : busRepayScoreDto) {
                                obversionScore = FormulaUtils.calcAdd(businessGroupScoreDto.getTelScore() == null ? BigDecimal.ZERO : businessGroupScoreDto.getTelScore() ,
                                        obversionScore);
                            }
                            BigDecimal seatScore = getSupervisorSeatScore(result, userId);
                            BigDecimal obScore = FormulaUtils.calcAdd(obversionScore, seatScore == null ? BigDecimal.ZERO : seatScore);
                            sumDto.setObversionScore(obScore);
                            sumDto.setObversionAdjustScore(obversionAdjustScore);
                            sumDto.setObversionDiffScore(FormulaUtils.calcSub(obScore, sumDto.getAssessObversionScore()));
                            BigDecimal roundObversionScore = FormulaUtils.roundBigDecimal(obScore, 2);
                            BigDecimal roundAssessObversionScore = FormulaUtils.roundBigDecimal(sumDto.getAssessObversionScore(), 2);
                            // 存储折算后分值明细
                            handleAssessDiffObversionScore(year, month, groupIds, businessId, nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, roundObversionScore, roundAssessObversionScore, assUserCountFeeRates, busUserCountFeeRates);
                            sumDto.setObversionDiffAdjustScore(FormulaUtils.calcSub(obversionAdjustScore, sumDto.getAssessObversionAdjustScore()));
                            BigDecimal roundAdjustObversionScore = FormulaUtils.roundBigDecimal(obversionAdjustScore, 2);
                            BigDecimal roundAssessAdjustObversionScore = FormulaUtils.roundBigDecimal(sumDto.getAssessObversionAdjustScore(), 2);
                            saveUserAdjustObversionDiffScore(groupIds, roundAdjustObversionScore, roundAssessAdjustObversionScore, year, month, businessId, adjustObversionScoreDto.getNewAdjustScoreList(), busUserCountFeeRates);
                        }
                        // 业务库分值信息
                        try {
                            bAssessDataManagerSumList.forEach(assessData->{
                                log.info("hua rui xin xiugai jingli ");
                                bAssessDataManagerSumMapper.updateAssessDataManagerSum(assessData);
                            });
                        }catch (Exception e){
                            log.info("==========Exception========"+e.getMessage());
                        }
                    }
                });
                executorService.shutdown();
            }
        }catch (Exception e){
            log.info("==CBE mokuai==="+e.getMessage());
        }
        // 蚂蚁 模块
        try {
            //蚂蚁模块
            if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCode())) {
                ExecutorService executorService = Executors.newSingleThreadExecutor();
                executorService.submit(() -> {
                    if (bAssessDataCollectorSumList.size() > 0) {
                        log.info("=====================bAssessDataCollectorSumList================="+bAssessDataCollectorSumList.size());
                        List<Long> userIds = bAssessDataCollectorSumList.stream().map(BAssessDataCollectorSum::getUserId).collect(Collectors.toList());
                        log.info("===userIds===="+userIds.size());
                        // 催收员考核侧分值
                        List<CommissionOverviewCollectorDto> asseslist = commissionOverviewCollectorAntMapper.selectUserScoreByAssesDate(year, month, userIds);
                        log.info("====asseslist====="+asseslist.size());
                        List<BusinessScoreDto> businessRepayScoreDtos = queryOperator(userIds, nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime(), year, month, false);
                        log.info("====businessRepayScoreDtos====="+businessRepayScoreDtos.size());
                        List<BusinessScoreDto> businessAdjustScoreDtos = queryOperator(userIds, nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime(), year, month, true);
                        log.info("====businessAdjustScoreDtos====="+businessAdjustScoreDtos.size());
                        Map<Long, CommissionOverviewCollectorDto> assesMap = asseslist.stream()
                                .collect(Collectors.toMap(CommissionOverviewCollectorDto::getUserId, Function.identity(), (k1, k2) -> k1));
                        // 催收员业务侧电催分值
                        Map<Long, BusinessScoreDto> busRepayMap = businessRepayScoreDtos.stream()
                                .collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                        // 催收员业务侧调整分值
                        Map<Long, BusinessScoreDto> busAdjustMap = businessAdjustScoreDtos.stream()
                                .collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                        for (BAssessDataCollectorSum sumDto : bAssessDataCollectorSumList) {
                            Long userId = sumDto.getUserId();
                            log.info("====userId====="+userId.toString());
                            CommissionOverviewCollectorDto overviewCollectordto = assesMap.getOrDefault(userId, null);
                            if (overviewCollectordto != null) {
                                sumDto.setAssessSumRepayScore(overviewCollectordto.getTelScore());
                                sumDto.setAssessSumAdjustScore(overviewCollectordto.getAdjustScore());
                            }
                            BusinessScoreDto busRepayDto = busRepayMap.getOrDefault(sumDto.getUserId(), null);
                            BusinessScoreDto busAdjustDto = busAdjustMap.getOrDefault(userId, null);
                            BigDecimal repayScore = BigDecimal.ZERO;
                            BigDecimal adjustScore = BigDecimal.ZERO;
                            if (busRepayDto != null) {
                                repayScore = FormulaUtils.calcAdd(busRepayDto.getSumRepayScore()  == null ? BigDecimal.ZERO : busRepayDto.getSumRepayScore()  , repayScore);
                            }
                            if (busAdjustDto != null) {
                                adjustScore = FormulaUtils.calcAdd(busAdjustDto.getSumAdjustSum() == null ? BigDecimal.ZERO : busAdjustDto.getSumAdjustSum() , adjustScore);
                            }
                            sumDto.setSumRepayScore(repayScore);
                            sumDto.setSumAdjustScore(adjustScore);
                            sumDto.setRepayDiffScore(FormulaUtils.calcSub(repayScore, sumDto.getAssessSumRepayScore()));
                            sumDto.setAdjustDiffScore(FormulaUtils.calcSub(adjustScore, sumDto.getAssessSumAdjustScore()));
                            BigDecimal roundRepayScore = FormulaUtils.roundBigDecimal(repayScore, 2);
                            BigDecimal roundAssessRepayScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumRepayScore(), 2);
                            BigDecimal roundAdjustScore = FormulaUtils.roundBigDecimal(adjustScore, 2);
                            BigDecimal roundAssessAdjustScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumAdjustScore(), 2);
                            BigDecimal repayDiffScore = FormulaUtils.calcSub(roundRepayScore, roundAssessRepayScore);
                            sumDto.setRepayDiffScore(repayDiffScore);
                            BigDecimal adjustDiffScore = FormulaUtils.calcSub(adjustScore, sumDto.getAssessSumAdjustScore());
                            sumDto.setAdjustDiffScore(adjustDiffScore);
                            saveUserRepayDiffScore(roundRepayScore, roundAssessRepayScore, year, month, businessId, nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, userId);
                            saveUserAdjustDiffScore(roundAdjustScore, roundAssessAdjustScore, year, month, businessId, userId);
                        }
                        try {
                            bAssessDataCollectorSumList.forEach(bassess->{
                                log.info("=====ma  yi xinkonguyuan xiugai====="+bassess.toString());
                                bAssessDataCollectorSumMapper.updateAssess(bassess);
                            });
                        }catch (Exception e){
                            log.info("信控员更新失败=="+e.getMessage());
                        }
                    }
                    if (bAssessDataSupervisorSumList.size() > 0) {
                        log.info("==========bAssessDataSupervisorSumList======="+bAssessDataSupervisorSumList.size());
                        try {
                            List<Long> userIds = bAssessDataSupervisorSumList.stream().map(BAssessDataSupervisorSum::getUserId).collect(Collectors.toList());
                            // 主管考核侧分值
                            List<CommissionOverviewSupervisorDto> asseslist = commissionOverviewSupervisorAntMapper.selectUserScoreByAssesDate(year, month, userIds);
                            Map<Long, CommissionOverviewSupervisorDto> assesMap = asseslist.stream().collect(Collectors.toMap(CommissionOverviewSupervisorDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            // 主管业务侧个人分值
                            List<BusinessScoreDto> busRepayScoreDto = queryOperator(userIds, nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime(), year, month, false);
                            List<BusinessScoreDto> busAdjustScoreDto = queryOperator(userIds, nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime(), year, month, true);
                            // 业务侧 个人电催分值
                            Map<Long, BusinessScoreDto> busRepayMap = busRepayScoreDto.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            // 业务侧 个人调整分值
                            Map<Long, BusinessScoreDto> busAdjustMap = busAdjustScoreDto.stream().collect(Collectors.toMap(BusinessScoreDto::getUserId, Function.identity(), (k1, k2) -> k1));
                            for (BAssessDataSupervisorSum sumDto : bAssessDataSupervisorSumList) {
                                Long userId = sumDto.getUserId();
                                CommissionOverviewSupervisorDto overviewSupervisorDto = assesMap.getOrDefault(userId, null);
                                if (overviewSupervisorDto != null) {
                                    // 考核侧 个人电催分值 个人调整分值  团队电催分值 团队调整分值
                                    BigDecimal individualTelScore = overviewSupervisorDto.getIndividualTelScore();
                                    BigDecimal individualAdjustScore = overviewSupervisorDto.getIndividualAdjustScore();
                                    BigDecimal teamTelScore = overviewSupervisorDto.getTeamTelScore();
                                    BigDecimal teamAdjustScore = overviewSupervisorDto.getTeamAdjustScore();
                                    sumDto.setAssessSumRepayScore(individualTelScore == null ? BigDecimal.ZERO : individualTelScore);
                                    sumDto.setAssessSumAdjustScore(individualAdjustScore == null ? BigDecimal.ZERO : individualAdjustScore );
                                    sumDto.setAssessSumGroupRepayScore(teamTelScore == null ? BigDecimal.ZERO :teamTelScore);
                                    sumDto.setAssessSumGroupAdjustScore(teamAdjustScore == null ? BigDecimal.ZERO : teamAdjustScore);
                                }
                                BigDecimal repayScore = BigDecimal.ZERO;
                                BigDecimal adjustScore = BigDecimal.ZERO;
                                BusinessScoreDto busRepayDto = busRepayMap.getOrDefault(userId, null);
                                BusinessScoreDto busAdjustDto = busAdjustMap.getOrDefault(userId, null);
                                if (busRepayDto != null) {
                                    repayScore = FormulaUtils.calcAdd(busRepayDto.getSumRepayScore()  == null ? BigDecimal.ZERO : busRepayDto.getSumRepayScore()  , repayScore);
                                }
                                if (busAdjustDto != null) {
                                    adjustScore = FormulaUtils.calcAdd(busAdjustDto.getSumAdjustSum() == null ? BigDecimal.ZERO : busAdjustDto.getSumAdjustSum() , adjustScore);
                                }
                                sumDto.setSumRepayScore(repayScore);
                                sumDto.setSumAdjustScore(adjustScore);
                                BigDecimal sumGroupRepayScore = handleANTSuperVisorGroupScore(userId, nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime(), requestSupervisorResult, supervisorIds);
                                // 业务侧 团队电催分值
                                sumDto.setSumGroupRepayScore(sumGroupRepayScore);
                                BigDecimal groupAdjustScore = handleANTSuperVisorAdjustGroupScore(year, month, userId, businessId, requestSupervisorResult, supervisorIds);
                                // 业务侧 团队调整分值
                                sumDto.setSumGroupAdjustScore(groupAdjustScore);
                                BigDecimal roundRepayScore = FormulaUtils.roundBigDecimal(sumDto.getSumRepayScore() == null ? BigDecimal.ZERO : sumDto.getSumRepayScore(), 2);
                                BigDecimal roundAssessRepayScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumRepayScore() == null ? BigDecimal.ZERO : sumDto.getAssessSumRepayScore(), 2);
                                BigDecimal roundAdjustScore = FormulaUtils.roundBigDecimal(sumDto.getSumAdjustScore() == null ? BigDecimal.ZERO : sumDto.getSumAdjustScore(), 2);
                                BigDecimal roundAssessAdjustScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumAdjustScore() == null ? BigDecimal.ZERO : sumDto.getAssessSumAdjustScore(), 2);
                                BigDecimal repayDiffScore = FormulaUtils.calcSub(roundRepayScore , roundAssessRepayScore);
                                BigDecimal adjustDiffScore = FormulaUtils.calcSub(roundAdjustScore, roundAssessAdjustScore);
                                sumDto.setRepayDiffScore(repayDiffScore);
                                sumDto.setAdjustDiffScore(adjustDiffScore);
                                // 存储个人差异明细
                                saveUserRepayDiffScore(roundRepayScore, roundAssessRepayScore, year, month, businessId, nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, userId);
                                saveUserAdjustDiffScore(roundAdjustScore, roundAssessAdjustScore, year, month, businessId, userId);
                                sumDto.setGroupRepayDiffScore(FormulaUtils.calcSub(sumGroupRepayScore == null ? BigDecimal.ZERO : sumGroupRepayScore, sumDto.getAssessSumGroupRepayScore()));
                                sumDto.setGroupAdjustDiffScore(FormulaUtils.calcSub(groupAdjustScore == null ? BigDecimal.ZERO : groupAdjustScore, sumDto.getAssessSumGroupAdjustScore()));
                                log.info("=======zhuguan sumDto======"+sumDto.toString());
                                BigDecimal roundGroupRepayScore = FormulaUtils.roundBigDecimal(sumGroupRepayScore == null ? BigDecimal.ZERO : sumGroupRepayScore , 2);
                                BigDecimal roundGroupAssessRepayScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumGroupRepayScore()  == null ? BigDecimal.ZERO :
                                        sumDto.getAssessSumGroupRepayScore(), 2);
                                BigDecimal roundGroupAdjustScore = FormulaUtils.roundBigDecimal(groupAdjustScore == null ? BigDecimal.ZERO : groupAdjustScore, 2);
                                BigDecimal roundGroupAssessAdjustScore = FormulaUtils.roundBigDecimal(sumDto.getAssessSumGroupAdjustScore() == null ? BigDecimal.ZERO :
                                        sumDto.getAssessSumGroupAdjustScore(), 2);
                                // 存储团队差异明细
                                saveUserSupervisorRepayDiffScore(requestSupervisorResult, roundGroupRepayScore, roundGroupAssessRepayScore, year, month, businessId,
                                        nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, userId, supervisorIds);
                                saveUserSupervisorAdjustRepayDiffScore(requestSupervisorResult, roundGroupAdjustScore, roundGroupAssessAdjustScore, year, month, businessId,
                                        userId, supervisorIds);
                            }
                            if (bAssessDataSupervisorSumList.size()>0){
                                try {
                                    bAssessDataSupervisorSumList.forEach(supervisor->{
                                        log.info("===mayi  mokuai xiugai zhuguan ==="+supervisor.toString());
                                        bAssessDataSupervisorSumMapper.updateSupervisor(supervisor);
                                    });
                                }catch (Exception e){
                                    log.info("==mayi zhuguan =="+e.getMessage());
                                }
                            }
                            //bAssessDataSupervisorSumMapper.batchUpdate(bAssessDataSupervisorSumList);
                        }catch (Exception e){
                            log.info("==============bAssessDataSupervisorSumList xuhuan=================="+e.getMessage());
                        }

                    }
                    if (bAssessDataManagerSumList.size() > 0) {
                        log.info("===========bAssessDataManagerSumList.size() > 0========"+bAssessDataManagerSumList.size());
                        List<Long> userIds = bAssessDataManagerSumList.stream().map(BAssessDataManagerSum::getUserId).collect(Collectors.toList());
                        // 考核侧分值信息
                        List<CommissionManageSummaryDto> asseslist = commissionManageSummaryAntMapper.selectUserScoreByAssesDate(year, month, userIds);
                        Map<Long, CommissionManageSummaryDto> assesMap = asseslist.stream().collect(Collectors.toMap(CommissionManageSummaryDto::getUserId, Function.identity(), (k1, k2) -> k1));
                        List<V3UserManagerAdjustScoreDto> v3UserManagerAdjustScoreDtoList = accountRepaymentANTMapper.getAntUserManagerAdjustScoreDetail(year, month);
                        // 查询考核侧折算比例表
                        List<UserCountFeeRateDto> assUserCountFeeRates = userCountFeeRateService.getAssessUserCountFeeRates();
                        // 查询业务侧折算比例表
                        List<UserCountFeeRateDto> busUserCountFeeRates = userCountFeeRateService.getBusUserCountFeeRates();
                        int flag = 0;
                        // 考核库折算分值 折算调整分值
                        for (BAssessDataManagerSum sumDto : bAssessDataManagerSumList) {
                            log.info("=======flag========"+ ++flag);
                            Long userId = sumDto.getUserId();
                            CommissionManageSummaryDto overviewSupervisorDto = assesMap.getOrDefault(userId, null);
                            BigDecimal assessObversionScore = BigDecimal.ZERO;
                            BigDecimal assessObversionAdjustScore = BigDecimal.ZERO;
                            if (overviewSupervisorDto != null) {
                                assessObversionScore = overviewSupervisorDto.getObversionScore();
                                assessObversionAdjustScore = overviewSupervisorDto.getObversionAdjustScore();
                            }
                            sumDto.setAssessObversionScore(assessObversionScore);
                            sumDto.setAssessObversionAdjustScore(assessObversionAdjustScore);
                            List<String> groupIds = getAssessGroupIds(requestManageResult, userId);
                            List<BusinessGroupScoreDto> busRepayScoreDto = new ArrayList<>();
                            BigDecimal obversionAdjustScore = BigDecimal.ZERO;
                            AdjustObversionScoreDto adjustObversionScoreDto = new AdjustObversionScoreDto();
                            log.info("groupIds.size"+groupIds.size());
                            if (groupIds.size() > 0) {
                                busRepayScoreDto = accountRepaymentANTMapper.getGroupObversionRepaymentDetail(nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime(), groupIds);
                                adjustObversionScoreDto = handleManagerAdjustObversionGroupScore(year, month, userId, businessId, managerIds, busUserCountFeeRates, v3UserManagerAdjustScoreDtoList, groupIds);
                                obversionAdjustScore = adjustObversionScoreDto.getAdjustObversionScore();
                            }
                            BigDecimal obversionScore = BigDecimal.ZERO;
                            for (BusinessGroupScoreDto businessGroupScoreDto : busRepayScoreDto) {
                                // 折算比例
                                BigDecimal obversionRate = userCountFeeRateService.getObversionRate(businessGroupScoreDto, null, busUserCountFeeRates);
                                // 折算分值
                                BigDecimal totalScore = BigDecimal.ZERO;
                                if(businessGroupScoreDto.getValidScore() != null){
                                    totalScore = FormulaUtils.calcRate(businessGroupScoreDto.getValidScore() == null ? BigDecimal.ZERO : businessGroupScoreDto.getValidScore(), obversionRate);
                                }
                                if (groupIds.contains(String.valueOf(businessGroupScoreDto.getGroupId()))) {
                                    obversionScore = FormulaUtils.calcAdd(obversionScore, totalScore == null ? BigDecimal.ZERO : totalScore);
                                }
                            }
                            sumDto.setObversionScore(obversionScore);
                            //todo这个值有问题 在排查
                            sumDto.setObversionAdjustScore(obversionAdjustScore);
                            log.info("userId="+userId+"====obversionAdjustScore===="+obversionAdjustScore);
                            sumDto.setObversionDiffScore(FormulaUtils.calcSub(obversionScore, sumDto.getAssessObversionScore() == null ?
                                    BigDecimal.ZERO : sumDto.getAssessObversionScore()));
                            sumDto.setObversionDiffAdjustScore(FormulaUtils.calcSub(obversionAdjustScore, sumDto.getAssessObversionAdjustScore() == null ?
                                    BigDecimal.ZERO :sumDto.getAssessObversionAdjustScore() ));
                            log.info("===========sumDto========"+sumDto.toString());
                            BigDecimal roundObversionScore = FormulaUtils.roundBigDecimal(obversionScore, 2);
                            BigDecimal roundAssessObversionScore = FormulaUtils.roundBigDecimal(sumDto.getAssessObversionScore()  == null ?
                                    BigDecimal.ZERO : sumDto.getAssessObversionScore(), 2);
                            // 存储折算后分值明细
                            handleAssessDiffObversionScore(year, month, groupIds, businessId, nodeDateDtoCbc, nodeDateDtoCbe, nodeDateDtoAnt, roundObversionScore, roundAssessObversionScore, assUserCountFeeRates, busUserCountFeeRates);
                            BigDecimal roundAdjustObversionScore = FormulaUtils.roundBigDecimal(obversionAdjustScore == null ? BigDecimal.ZERO : obversionAdjustScore , 2);
                            BigDecimal roundAssessAdjustObversionScore = FormulaUtils.roundBigDecimal(sumDto.getAssessObversionAdjustScore() == null ? BigDecimal.ZERO : sumDto.getAssessObversionAdjustScore() , 2);
                            saveUserAdjustObversionDiffScore(groupIds, roundAdjustObversionScore, roundAssessAdjustObversionScore, year, month, businessId, adjustObversionScoreDto.getNewAdjustScoreList(), busUserCountFeeRates);
                        }
                        try {
                            log.info("======bAssessDataManagerSumList===="+bAssessDataManagerSumList.size());
                            bAssessDataManagerSumList.forEach(assessData->{
                                log.info("mayi mokuai  xiugai jingli "+assessData.toString());
                                bAssessDataManagerSumMapper.updateAssessDataManagerSum(assessData);
                            });
                        }catch (Exception e){
                            log.info("==========mayi jingli gengxin shibai ========"+e.getMessage());
                        }
                    }
                });
                executorService.shutdown();
            }
        }catch (Exception e){
            log.info("==ANT mokuai==="+e.getMessage());
        }
    }

    /**
     * 存储折算分值明细
     * @param year
     * @param month
     * @param groupIds
     * @param businessId
     */
    private void handleAssessDiffObversionScore(Integer year, Integer month, List<String> groupIds, String businessId, NodeDateDto nodeDateDtoCbc,
                                                NodeDateDto nodeDateDtoCbe, NodeDateDto nodeDateDtoAnt, BigDecimal roundObversionScore, BigDecimal roundAssessObversionScore, List<UserCountFeeRateDto> assUserCountFeeRates, List<UserCountFeeRateDto> busUserCountFeeRates) {

       try {
           log.info("===存储折算后分值明细==");
           if (!FormulaUtils.isEqu(roundObversionScore, roundAssessObversionScore)) {
               List<PerfRepaymentDto> assessRepaymentList = new ArrayList<>();
               List<BusinessGroupScoreDto> busRepayScoreDto = new ArrayList<>();
               if (businessId.equals("1")) {
                   assessRepaymentList = perfRepaymentMapper.getNormalRepaymentsByGroupIds(year, month, groupIds, null);
                   busRepayScoreDto = accountRepaymentCBCMapper.getObversionRepaymentDetail(nodeDateDtoCbc.getStartTime(), nodeDateDtoCbc.getEndTime(), groupIds);
               }
               if (businessId.equals("2")) {
                   assessRepaymentList = perfRepaymentCbeMapper.getNormalRepaymentsByGroupIds(year, month, groupIds, null);
                   busRepayScoreDto = accountRepaymentCBEMapper.getObversionRepaymentDetail(nodeDateDtoCbe.getStartTime(), nodeDateDtoCbe.getEndTime(), groupIds);
               }
               if (businessId.equals("3")) {
                   assessRepaymentList = perfRepaymentAntMapper.getNormalRepaymentsByGroupIds(year, month, groupIds, null);
                   busRepayScoreDto = accountRepaymentANTMapper.getObversionRepaymentDetail(nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime(), groupIds);
               }
               Map<Long, PerfRepaymentDto> assesMap = assessRepaymentList.stream().collect(Collectors.toMap(PerfRepaymentDto::getId, Function.identity(), (k1, k2) -> k1));
               Map<Long, BusinessGroupScoreDto> busMap = busRepayScoreDto.stream().collect(Collectors.toMap(BusinessGroupScoreDto::getId, Function.identity(), (k1, k2) -> k1));
               List<Long> repaymentIds = busRepayScoreDto.stream().map(BusinessGroupScoreDto::getId).collect(Collectors.toList());
               // 考核库个人还款明细
               List<BAssessDiffData> addBAssessDiffDatas = new ArrayList<>();
               List<BAssessDiffData> updateAssessDiffDatas = new ArrayList<>();
               if (!CollectionUtils.isEmpty(repaymentIds)) {
                   List<BAssessDiffData> bAssessDiffDatas = bAssessDiffDataMapper.getDiffDataByRepaymentIds(repaymentIds);
                   Map<Long, BAssessDiffData> bAssessDiffDatasMap = bAssessDiffDatas.stream().collect(Collectors.toMap(BAssessDiffData::getRepaymentId, Function.identity(), (k1, k2) -> k1));
                   repaymentIds.forEach(o -> {
                       BAssessDiffData bAssessDiffData = bAssessDiffDatasMap.get(o);
                       if (bAssessDiffData == null) {
                           bAssessDiffData = new BAssessDiffData();
                           bAssessDiffData.setId(UUIDUtil.getUUID());
                       }
                       BusinessGroupScoreDto busMapOrDefault = busMap.getOrDefault(o, null);
                       BigDecimal obversionScore = BigDecimal.ZERO;
                       if (busMapOrDefault != null) {
                           //如果是 cbc 、cbe 的业务则进行调整
                           if(businessId.equals("1") || businessId.equals("2")){
                               obversionScore = busMapOrDefault.getValidScore();
                           }else{
                               // 折算比例
                               BigDecimal obversionRate = userCountFeeRateService.getObversionRate(busMapOrDefault, null, busUserCountFeeRates);
                               log.info("================ObversionRate zhesaunbili==================="+obversionRate);
                               obversionScore = FormulaUtils.calcRate(busMapOrDefault.getValidScore(), obversionRate);
                               // 折算分值
                              // obversionScore = busMapOrDefault.getValidScore();
                           }
                           bAssessDiffData.setRepaymentId(busMapOrDefault.getId());
                           bAssessDiffData.setAssessYear(String.valueOf(year));
                           bAssessDiffData.setAssessMonth(String.valueOf(month));
                           bAssessDiffData.setBusinessId(businessId);
                           bAssessDiffData.setUnitId(busMapOrDefault.getUnitId());
                           bAssessDiffData.setBusUnitName(busMapOrDefault.getUnitName());
                           bAssessDiffData.setGroupId(busMapOrDefault.getGroupId());
                           bAssessDiffData.setBusGroupName(busMapOrDefault.getGroupName());
                           bAssessDiffData.setUserId(busMapOrDefault.getUserId());
                           bAssessDiffData.setBusUserName(busMapOrDefault.getUserName());
                           bAssessDiffData.setBusRepayRemark(busMapOrDefault.getRepayRemark());
                           bAssessDiffData.setBusCustomerName(busMapOrDefault.getCustomerName());
                           bAssessDiffData.setBusProvinceName(busMapOrDefault.getProvinceName());
                           bAssessDiffData.setBusAccountAge(busMapOrDefault.getAccountAge());
                           bAssessDiffData.setBusInternalAssessType(busMapOrDefault.getInternalAssessType());
                           bAssessDiffData.setBusServiceName(busMapOrDefault.getServiceName());
                           bAssessDiffData.setBusProductType(busMapOrDefault.getProductType());
                           bAssessDiffData.setBusEntrustDate(busMapOrDefault.getEntrustDate());
                           bAssessDiffData.setBusSumObversionScore(obversionScore);
                           bAssessDiffData.setCreateTime(DateUtils.now());
                       }
                       PerfRepaymentDto assesMapOrDefault = assesMap.getOrDefault(o, null);
                       if (assesMapOrDefault != null) {
                           BigDecimal assObversionScore;
                           if(businessId.equals("1") || businessId.equals("2")){
                               assObversionScore = assesMapOrDefault.getSumValidScore();
                           }else
                           {
                               BigDecimal assObversionRate = userCountFeeRateService.getAssObversionRate(assesMapOrDefault, null, assUserCountFeeRates);
                               log.info("================assObversionRate zhesaunbili==================="+assObversionRate);
                               assObversionScore = FormulaUtils.calcRate(assesMapOrDefault.getSumValidScore(), assObversionRate);
                               // 折算分值
                               //assesMapOrDefault.getSumValidScore();
                               if (FormulaUtils.isEqu(FormulaUtils.roundBigDecimal(assObversionScore, 2),
                                       FormulaUtils.roundBigDecimal(obversionScore, 2))) {
                                   return;
                               }
                           }
                           bAssessDiffData.setAssessUnitName(assesMapOrDefault.getUnitName());
                           bAssessDiffData.setAssessGroupName(assesMapOrDefault.getGroupName());
                           bAssessDiffData.setAssessUserName(assesMapOrDefault.getUserName());
                           bAssessDiffData.setAssessRepayRemark(assesMapOrDefault.getRepayRemark());
                           bAssessDiffData.setAssessCustomerName(assesMapOrDefault.getCustomerName());
                           bAssessDiffData.setAssessProvinceName(assesMapOrDefault.getProvinceName());
                           bAssessDiffData.setAssessAccountAge(assesMapOrDefault.getAccountAge());
                           bAssessDiffData.setAssessInternalAssessType(assesMapOrDefault.getInternalAssessType());
                           bAssessDiffData.setAssessServiceName(assesMapOrDefault.getServiceName());
                           bAssessDiffData.setAssessProductType(assesMapOrDefault.getProductType());
                           bAssessDiffData.setAssessEntrustDate(assesMapOrDefault.getEntrustDate());
                           bAssessDiffData.setAssessSumObversionScore(assObversionScore);
                       }
                       if (bAssessDiffData.getId() != null) {
                           log.info("=========updateAssessDiffDatas.add========");
                           updateAssessDiffDatas.add(bAssessDiffData);
                       } else {
                           log.info("=========addBAssessDiffDatas.add========");
                           addBAssessDiffDatas.add(bAssessDiffData);
                       }
                   });

                   if (updateAssessDiffDatas.size() > 0) {
                       updateAssessDiffDatas.forEach(diffData->{
                           log.info("=========addBAssessDiffDatas.update========");
                           bAssessDiffDataMapper.updateDiffData(diffData);
                       });
                       //bAssessDiffDataMapper.batchUpdate(updateAssessDiffDatas);
                   }
               }
               try {
                   if (addBAssessDiffDatas.size() > 0) {
                       log.info("=========addBAssessDiffDatas.insert========");
                       bAssessDiffDataMapper.batchInsert(addBAssessDiffDatas);
                   }
               }catch (Exception e){
                   log.info("==bAssessDiffDataMapper.batchInsert=="+e.getMessage());
               }
           }
       }catch (Exception e){
           log.info("===handleAssessDiffObversionScore==="+e.getMessage());
       }

    }

    /**
     * 存储折算调整分值明细
     *
     * @param groupIds
     * @param roundObversionScore
     * @param roundAssessObversionScore
     * @param year
     * @param month
     * @param businessId
     */
    private void saveUserAdjustObversionDiffScore(List<String> groupIds, BigDecimal roundObversionScore, BigDecimal roundAssessObversionScore, Integer year, Integer month, String businessId,
                                                  List<V3UserManagerAdjustScoreDto> newAdjustScoreList, List<UserCountFeeRateDto> userCountFeeRates) {
        try {
            if (!FormulaUtils.isEqu(roundObversionScore, roundAssessObversionScore)) {
                // 考核库个人还款明细
                List<BAssessAdjustDiffData> addBAssessDiffDatas = new ArrayList<>();
                List<BAssessAdjustDiffData> updateAssessDiffDatas = new ArrayList<>();
                List<V3UserManagerAdjustScoreDto> perfRepaymentDtos = new ArrayList<>();
                if (businessId.equals("1")) {
                    perfRepaymentDtos = perfRepaymentAdjustMapper.getNormalAdjustRepaymentsByGroup(year, month);
                }
                if (businessId.equals("2")) {
                    perfRepaymentDtos = perfRepaymentAdjustCbeMapper.getNormalAdjustRepaymentsByGroup(year, month);
                }
                if (businessId.equals("3")) {
                    perfRepaymentDtos = perfRepaymentAdjustAntMapper.getNormalAdjustRepaymentsByGroup(year, month);
                    log.info("========perfRepaymentDtos======"+perfRepaymentDtos.size());
                }
                Map<Long, V3UserManagerAdjustScoreDto> assesMap = perfRepaymentDtos.stream().collect(Collectors.toMap(V3UserManagerAdjustScoreDto::getId, Function.identity(), (k1, k2) -> k1));
                if (!CollectionUtils.isEmpty(newAdjustScoreList)) {
                    List<Long> adjustIds = newAdjustScoreList.stream().map(V3UserManagerAdjustScoreDto::getId).collect(Collectors.toList());
                    List<BAssessAdjustDiffData> bAssessAdjustDiffDatas = bAssessAdjustDiffDataMapper.getDiffDataByAdjustIds(adjustIds);
                    Map<String, BAssessAdjustDiffData> bAssessAdjustDiffDataMap = bAssessAdjustDiffDatas.stream().collect(Collectors.toMap(BAssessAdjustDiffData::getId, Function.identity(), (k1, k2) -> k1));
                    adjustIds.forEach(o -> {
                        BAssessAdjustDiffData bAssessDiffData = bAssessAdjustDiffDataMap.get(o);
                        if (bAssessDiffData == null) {
                            bAssessDiffData = new BAssessAdjustDiffData();
                            bAssessDiffData.setId(UUIDUtil.getUUID());
                        }
                        Map<Long, V3UserManagerAdjustScoreDto> busMap = new HashMap<>();
                        if (!CollectionUtils.isEmpty(newAdjustScoreList)) {
                            busMap = newAdjustScoreList.stream().collect(Collectors.toMap(V3UserManagerAdjustScoreDto::getId, Function.identity(), (k1, k2) -> k1));
                        }
                        V3UserManagerAdjustScoreDto busMapOrDefault = busMap.getOrDefault(o, null);
                        if (busMapOrDefault != null) {
                            bAssessDiffData.setAdjustId(o);
                            bAssessDiffData.setAssessYear(String.valueOf(year));
                            bAssessDiffData.setAssessMonth(String.valueOf(month));
                            bAssessDiffData.setBusinessId(businessId);
                            bAssessDiffData.setUnitId(busMapOrDefault.getUnitId());
                            bAssessDiffData.setBusUnitName(busMapOrDefault.getUnitName());
                            bAssessDiffData.setGroupId(busMapOrDefault.getGroupId());
                            bAssessDiffData.setBusGroupName(busMapOrDefault.getGroupName());
                            bAssessDiffData.setUserId(busMapOrDefault.getUserId());
                            bAssessDiffData.setBusUserName(busMapOrDefault.getUserName());
                            bAssessDiffData.setBusRepayRemark(busMapOrDefault.getRepayRemark());
                            bAssessDiffData.setBusCustomerName(busMapOrDefault.getCustomerName());
                            bAssessDiffData.setBusProvinceName(busMapOrDefault.getProvinceName());
                            bAssessDiffData.setBusAccountAge(busMapOrDefault.getAccountAge());
                            bAssessDiffData.setBusInternalAssessType(busMapOrDefault.getInternalAssessType());
                            bAssessDiffData.setBusServiceName(busMapOrDefault.getServiceName());
                            bAssessDiffData.setBusProductType(busMapOrDefault.getProductType());
                            bAssessDiffData.setBusEntrustDate(busMapOrDefault.getEntrustDate());
                            BigDecimal obversionScore = BigDecimal.ZERO;
                            if(businessId.equals("1") || businessId.equals("2")){
                                obversionScore = busMapOrDefault.getTotalScore();
                            }else {
                                // 折算比例
                                BigDecimal obversionRate = userCountFeeRateService.getObversionRate(null, busMapOrDefault, userCountFeeRates);
                                log.info("======obversionRate======"+obversionRate);
                                obversionScore = FormulaUtils.calcRate(busMapOrDefault.getTotalScore(), obversionRate);
                                // 折算分值
                               // obversionScore = busMapOrDefault.getTotalScore();
                                log.info("======zhesuan fenzhi======"+obversionScore);
                            }
                            bAssessDiffData.setBusSumAdjustObversionScore(obversionScore);
                            bAssessDiffData.setCreateTime(DateUtils.now());
                        }
                        V3UserManagerAdjustScoreDto assesMapOrDefault = assesMap.getOrDefault(o, null);
                        if (assesMapOrDefault != null) {
                            bAssessDiffData.setAssessUnitName(assesMapOrDefault.getUnitName());
                            bAssessDiffData.setAssessGroupName(assesMapOrDefault.getGroupName());
                            bAssessDiffData.setAssessUserName(assesMapOrDefault.getUserName());
                            bAssessDiffData.setAssessRepayRemark(assesMapOrDefault.getRepayRemark());
                            bAssessDiffData.setBusCustomerName(assesMapOrDefault.getCustomerName());
                            bAssessDiffData.setBusProvinceName(assesMapOrDefault.getProvinceName());
                            bAssessDiffData.setBusAccountAge(assesMapOrDefault.getAccountAge());
                            bAssessDiffData.setBusInternalAssessType(assesMapOrDefault.getInternalAssessType());
                            bAssessDiffData.setBusServiceName(assesMapOrDefault.getServiceName());
                            bAssessDiffData.setBusProductType(assesMapOrDefault.getProductType());
                            bAssessDiffData.setBusEntrustDate(assesMapOrDefault.getEntrustDate());
                            BigDecimal obversionScore = BigDecimal.ZERO;
                            if(businessId.equals("1") || businessId.equals("2")){
                                obversionScore = assesMapOrDefault.getTotalScore();
                            }else{
                                BigDecimal obversionRate = userCountFeeRateService.getAssObversionRate(null, assesMapOrDefault, userCountFeeRates);
                                log.info("==========zhesuanbli bili===="+obversionRate);
                                obversionScore = FormulaUtils.calcRate(assesMapOrDefault.getTotalScore(), obversionRate);
                                // 折算分值
                                //obversionScore = assesMapOrDefault.getTotalScore();
                            }
                            bAssessDiffData.setAssessSumAdjustObversionScore(obversionScore);
                            if (FormulaUtils.isEqu(FormulaUtils.roundBigDecimal(bAssessDiffData.getBusSumAdjustObversionScore(), 2),
                                    FormulaUtils.roundBigDecimal(bAssessDiffData.getAssessSumAdjustObversionScore(), 2))) {
                                log.info("====bAssessDiffData.getBusSumAdjustObversionScore()==="+bAssessDiffData.getBusSumAdjustObversionScore()
                                +"===bAssessDiffData.getAssessSumAdjustObversionScore()=="+bAssessDiffData.getAssessSumAdjustObversionScore());
                                return;
                            }
                        }
                        BAssessAdjustDiffData  adjustDiffData = bAssessAdjustDiffDataMapper.findAdjustDiffDataById(bAssessDiffData.getId()
                                == null ? UUID.randomUUID().toString() : bAssessDiffData.getId());
                        if (adjustDiffData != null) {
                            log.info("====updateAssessDiffDatas.add=======");
                            updateAssessDiffDatas.add(bAssessDiffData);
                        } else {
                            log.info("====addBAssessDiffDatas.add=======");
                            addBAssessDiffDatas.add(bAssessDiffData);
                        }
                    });
                }
                log.info("=====updateAssessDiffDatas====="+updateAssessDiffDatas.size());
                if (updateAssessDiffDatas.size() > 0) {
                    try {
                        updateAssessDiffDatas.forEach(bAssessAdjustDiffData -> {
                            log.info("== bAssessAdjustDiffDataMapper.updaeDiffData==");
                            bAssessAdjustDiffDataMapper.updaeDiffData(bAssessAdjustDiffData);
                        });
                        //bAssessAdjustDiffDataMapper.batchUpdate(updateAssessDiffDatas);
                    }catch (Exception e){
                        log.info("== bAssessAdjustDiffDataMapper.updaeDiffData=="+e.getMessage());
                    }

                }
                log.info("=====addBAssessDiffDatas====="+addBAssessDiffDatas.size());
                if (addBAssessDiffDatas.size() > 0) {
                    try {
                        bAssessAdjustDiffDataMapper.batchInsert(addBAssessDiffDatas);
                    }catch (Exception e){
                        log.info("== bAssessAdjustDiffDataMapper.batchInsert=="+e.getMessage());
                    }

                }
            }
        }catch (Exception e){
            log.info("==saveUserAdjustObversionDiffScore==="+e.getMessage());
        }

    }

    /**
     * 存储团队调整差异明细
     *
     * @param requestSupervisorResult
     * @param adjustScore
     * @param assessAdjustScore
     * @param year
     * @param month
     * @param businessId
     * @param userId
     * @param supervisorIds
     */
    private void saveUserSupervisorAdjustRepayDiffScore(String requestSupervisorResult, BigDecimal adjustScore, BigDecimal assessAdjustScore,
                                                        Integer year, Integer month, String businessId, Long userId, List<String> supervisorIds) {
        try {
            // 获取考核人员配置  返回主管对应组id
            List<String> groupIds = getAssessGroupIds(requestSupervisorResult, userId);
            List<String> supervisorIdsNew = supervisorIds;
            supervisorIdsNew.remove(String.valueOf(userId));
            if (!FormulaUtils.isEqu(adjustScore, assessAdjustScore) && !CollectionUtils.isEmpty(groupIds)) {
                // 考核库个人还款明细
                List<BAssessAdjustDiffData> addBAssessDiffDatas = new ArrayList<>();
                List<BAssessAdjustDiffData> updateAssessDiffDatas = new ArrayList<>();
                List<PerfRepaymentAdjustDto> perfRepaymentAdjustDtos = new ArrayList<>();
                List<AccountRepaymentAdjustUserScore> adjustRepaymentDtos = new ArrayList<>();
                if (businessId.equals("1")) {
                    perfRepaymentAdjustDtos = perfRepaymentAdjustMapper.getNormalAdjustRepaymentsByGroupIds(year, month, groupIds, supervisorIdsNew);
                    adjustRepaymentDtos = accountRepaymentAdjustCBCMapper.getNormalRepaymentAdjustDetailsByGroupIds(year, month, groupIds, supervisorIdsNew);
                    //adjustRepaymentDtos = accountRepaymentAdjustV3Mapper.getNormalRepaymentAdjustDetailsByGroupIds(year, month, groupIds, supervisorIdsNew);
                }
                if (businessId.equals("2")) {
                    perfRepaymentAdjustDtos = perfRepaymentAdjustCbeMapper.getNormalAdjustRepaymentsByGroupIds(year, month, groupIds, supervisorIdsNew);
                    adjustRepaymentDtos = accountRepaymentAdjustCBEMapper.getNormalCbeRepaymentAdjustDetailsByGroupIds(year, month, groupIds, supervisorIdsNew);
                    //adjustRepaymentDtos = accountRepaymentAdjustV3Mapper.getNormalCbeRepaymentAdjustDetailsByGroupIds(year, month, groupIds, supervisorIdsNew);
                }
                if (businessId.equals("3")) {
                    perfRepaymentAdjustDtos = perfRepaymentAdjustAntMapper.getNormalAdjustRepaymentsByGroupIds(year, month, groupIds, supervisorIdsNew);
                    adjustRepaymentDtos = accountRepaymentANTMapper.getNormalAntRepaymentAdjustDetailsByGroupIds(year, month, groupIds, supervisorIdsNew);
                }
                Map<Long, PerfRepaymentAdjustDto> assesMap = perfRepaymentAdjustDtos.stream().collect(Collectors.toMap(PerfRepaymentAdjustDto::getId, Function.identity(), (k1, k2) -> k1));
                Map<Long, AccountRepaymentAdjustUserScore> busMap = adjustRepaymentDtos.stream().collect(Collectors.toMap(AccountRepaymentAdjustUserScore::getId, Function.identity(), (k1, k2) -> k1));
                List<Long> adjustIds = adjustRepaymentDtos.stream().map(AccountRepaymentAdjustUserScore::getId).collect(Collectors.toList());
                List<BAssessAdjustDiffData> bAssessAdjustDiffDatas = bAssessAdjustDiffDataMapper.getDiffDataByAdjustIds(adjustIds);
                Map<String, BAssessAdjustDiffData> bAssessAdjustDiffDataMap = bAssessAdjustDiffDatas.stream().collect(Collectors.toMap(BAssessAdjustDiffData::getId, Function.identity(), (k1, k2) -> k1));
                if (!CollectionUtils.isEmpty(adjustIds)) {
                    adjustIds.forEach(o -> {
                        BAssessAdjustDiffData bAssessAdjustDiffData = bAssessAdjustDiffDataMap.get(o);
                        if (bAssessAdjustDiffData == null) {
                            bAssessAdjustDiffData = new BAssessAdjustDiffData();
                            bAssessAdjustDiffData.setId(UUIDUtil.getUUID());
                        }
                        BigDecimal busAdjustScore = BigDecimal.ZERO;
                        AccountRepaymentAdjustUserScore busMapOrDefault = busMap.getOrDefault(o, null);
                        if (busMapOrDefault != null) {
                            bAssessAdjustDiffData.setAssessYear(String.valueOf(year));
                            bAssessAdjustDiffData.setAssessMonth(String.valueOf(month));
                            bAssessAdjustDiffData.setBusinessId(businessId);
                            bAssessAdjustDiffData.setAdjustId(busMapOrDefault.getId());
                            bAssessAdjustDiffData.setUnitId(busMapOrDefault.getUnitId());
                            bAssessAdjustDiffData.setBusUnitName(busMapOrDefault.getUnitName());
                            bAssessAdjustDiffData.setGroupId(busMapOrDefault.getGroupId());
                            bAssessAdjustDiffData.setBusGroupName(busMapOrDefault.getGroupName());
                            bAssessAdjustDiffData.setUserId(busMapOrDefault.getUserId());
                            bAssessAdjustDiffData.setBusUserName(busMapOrDefault.getUserName());
                            bAssessAdjustDiffData.setBusRepayRemark(busMapOrDefault.getRepayRemark());
                            bAssessAdjustDiffData.setBusCustomerName(busMapOrDefault.getCustomerName());
                            bAssessAdjustDiffData.setBusProvinceName(busMapOrDefault.getProvinceName());
                            bAssessAdjustDiffData.setBusAccountAge(busMapOrDefault.getAccountAge());
                            bAssessAdjustDiffData.setBusInternalAssessType(busMapOrDefault.getInternalAssessType());
                            bAssessAdjustDiffData.setBusServiceName(busMapOrDefault.getServiceName());
                            bAssessAdjustDiffData.setBusProductType(busMapOrDefault.getProductType());
                            bAssessAdjustDiffData.setBusEntrustDate(busMapOrDefault.getEntrustDate());
                            bAssessAdjustDiffData.setBusSumAdjustScore(busMapOrDefault.getAdjustScore());
                            bAssessAdjustDiffData.setCreateTime(DateUtils.now());
                            busAdjustScore = busMapOrDefault.getAdjustScore();
                        }
                        PerfRepaymentAdjustDto assesMapOrDefault = assesMap.getOrDefault(o, null);
                        if (assesMapOrDefault != null) {
                            bAssessAdjustDiffData.setAssessUnitName(assesMapOrDefault.getUnitName());
                            bAssessAdjustDiffData.setAssessGroupName(assesMapOrDefault.getGroupName());
                            bAssessAdjustDiffData.setAssessUserName(assesMapOrDefault.getUserName());
                            bAssessAdjustDiffData.setAssessRepayRemark(assesMapOrDefault.getRepayRemark());
                            bAssessAdjustDiffData.setAssessSumAdjustScore(assesMapOrDefault.getTotalScore());
                            bAssessAdjustDiffData.setAssessCustomerName(assesMapOrDefault.getCustomerName());
                            bAssessAdjustDiffData.setAssessProvinceName(assesMapOrDefault.getProvinceName());
                            bAssessAdjustDiffData.setAssessAccountAge(assesMapOrDefault.getAccountAge());
                            bAssessAdjustDiffData.setAssessInternalAssessType(assesMapOrDefault.getInternalAssessType());
                            bAssessAdjustDiffData.setAssessServiceName(assesMapOrDefault.getServiceName());
                            bAssessAdjustDiffData.setAssessProductType(assesMapOrDefault.getProductType());
                            bAssessAdjustDiffData.setAssessEntrustDate(assesMapOrDefault.getEntrustDate());
                            if (FormulaUtils.isEqu(FormulaUtils.roundBigDecimal(assesMapOrDefault.getTotalScore(), 2),
                                    FormulaUtils.roundBigDecimal(busAdjustScore, 2))) {
                                return;
                            }
                        }
                        if (bAssessAdjustDiffData.getId() != null) {
                            updateAssessDiffDatas.add(bAssessAdjustDiffData);
                        } else {
                            addBAssessDiffDatas.add(bAssessAdjustDiffData);
                        }
                    });
                }
                try {
                    if (updateAssessDiffDatas.size() > 0) {
                        updateAssessDiffDatas.forEach(bAssessAdjustDiffData -> {
                            bAssessAdjustDiffDataMapper.updaeDiffData(bAssessAdjustDiffData);
                        });
                        //bAssessAdjustDiffDataMapper.batchUpdate(updateAssessDiffDatas);
                    }
                    if (addBAssessDiffDatas.size() > 0) {
                        bAssessAdjustDiffDataMapper.batchInsert(addBAssessDiffDatas);
                    }
                }catch (Exception e){
                    log.info("====flush b_assess_adjust_diff_data  shibai===="+e.getMessage());
                }

            }
        }catch (Exception e){
            log.info("====saveUserSupervisorAdjustRepayDiffScore===="+e.getMessage());
        }

    }

    /**
     * 存储调整分值差异
     *
     * @param adjustScore
     * @param assessAdjustScore
     * @param year
     * @param month
     * @param businessId
     * @param userId
     */
    private void saveUserAdjustDiffScore(BigDecimal adjustScore, BigDecimal assessAdjustScore, Integer year,
                                         Integer month, String businessId, Long userId) {
        try {
            if (!FormulaUtils.isEqu(adjustScore, assessAdjustScore)) {
                // 考核库个人还款明细
                List<BAssessAdjustDiffData> addBAssessDiffDatas = new ArrayList<>();
                List<BAssessAdjustDiffData> updateAssessDiffDatas = new ArrayList<>();
                List<PerfRepaymentAdjustDto> perfRepaymentAdjustDtos = new ArrayList<>();
                List<AccountRepaymentAdjustUserScore> adjustRepaymentDtos = new ArrayList<>();
                if (businessId.equals("1")) {
                    perfRepaymentAdjustDtos = perfRepaymentAdjustMapper.getNormalAdjustRepayments(year, month, Arrays.asList(userId));
                    adjustRepaymentDtos =  accountRepaymentAdjustCBCMapper.getNormalRepaymentAdjustDetails(year, month, Arrays.asList(userId));
                }
                if (businessId.equals("2")) {
                    perfRepaymentAdjustDtos = perfRepaymentAdjustCbeMapper.getNormalAdjustRepayments(year, month, Arrays.asList(userId));
                    adjustRepaymentDtos = accountRepaymentAdjustCBEMapper.getNormalCbeRepaymentAdjustDetails(year, month, Arrays.asList(userId));
                    // adjustRepaymentDtos = accountRepaymentAdjustV3Mapper.getNormalCbeRepaymentAdjustDetails(year, month, Arrays.asList(userId));
                }
                if (businessId.equals("3")) {
                    perfRepaymentAdjustDtos = perfRepaymentAdjustAntMapper.getNormalAdjustRepayments(year, month, Arrays.asList(userId));
                    adjustRepaymentDtos = accountRepaymentANTMapper.getNormalAntRepaymentAdjustDetails(year, month, Arrays.asList(userId));
                }
                Map<Long, PerfRepaymentAdjustDto> assesMap = perfRepaymentAdjustDtos.stream().collect(Collectors.toMap(PerfRepaymentAdjustDto::getId, Function.identity(), (k1, k2) -> k1));
                Map<Long, AccountRepaymentAdjustUserScore> busMap = adjustRepaymentDtos.stream().collect(Collectors.toMap(AccountRepaymentAdjustUserScore::getId, Function.identity(), (k1, k2) -> k1));
                List<Long> adjustIds = adjustRepaymentDtos.stream().map(AccountRepaymentAdjustUserScore::getId).collect(Collectors.toList());
                if (!CollectionUtils.isEmpty(adjustIds)) {
                    List<BAssessAdjustDiffData> bAssessAdjustDiffDatas = bAssessAdjustDiffDataMapper.getDiffDataByAdjustIds(adjustIds);
                    Map<String, BAssessAdjustDiffData> bAssessAdjustDiffDataMap = bAssessAdjustDiffDatas.stream().collect(Collectors.toMap(BAssessAdjustDiffData::getId, Function.identity(), (k1, k2) -> k1));
                    adjustIds.forEach(o -> {
                        BAssessAdjustDiffData bAssessAdjustDiffData = bAssessAdjustDiffDataMap.get(o);
                        if (bAssessAdjustDiffData == null) {
                            bAssessAdjustDiffData = new BAssessAdjustDiffData();
                            bAssessAdjustDiffData.setId(UUIDUtil.getUUID());
                        }
                        BigDecimal busAdjustScore = BigDecimal.ZERO;
                        AccountRepaymentAdjustUserScore busMapOrDefault = busMap.getOrDefault(o, null);
                        if (busMapOrDefault != null) {
                            bAssessAdjustDiffData.setAssessYear(String.valueOf(year));
                            bAssessAdjustDiffData.setAssessMonth(String.valueOf(month));
                            bAssessAdjustDiffData.setBusinessId(businessId);
                            bAssessAdjustDiffData.setAdjustId(busMapOrDefault.getId());
                            bAssessAdjustDiffData.setUnitId(busMapOrDefault.getUnitId());
                            bAssessAdjustDiffData.setBusUnitName(busMapOrDefault.getUnitName());
                            bAssessAdjustDiffData.setGroupId(busMapOrDefault.getUnitId());
                            bAssessAdjustDiffData.setBusGroupName(busMapOrDefault.getGroupName());
                            bAssessAdjustDiffData.setUserId(busMapOrDefault.getUserId());
                            bAssessAdjustDiffData.setBusUserName(busMapOrDefault.getUserName());
                            bAssessAdjustDiffData.setBusRepayRemark(busMapOrDefault.getRepayRemark());
                            bAssessAdjustDiffData.setBusCustomerName(busMapOrDefault.getCustomerName());
                            bAssessAdjustDiffData.setBusProvinceName(busMapOrDefault.getProvinceName());
                            bAssessAdjustDiffData.setBusAccountAge(busMapOrDefault.getAccountAge());
                            bAssessAdjustDiffData.setBusInternalAssessType(busMapOrDefault.getInternalAssessType());
                            bAssessAdjustDiffData.setBusServiceName(busMapOrDefault.getServiceName());
                            bAssessAdjustDiffData.setBusProductType(busMapOrDefault.getProductType());
                            bAssessAdjustDiffData.setBusEntrustDate(busMapOrDefault.getEntrustDate());
                            bAssessAdjustDiffData.setBusSumAdjustScore(busMapOrDefault.getAdjustScore());
                            bAssessAdjustDiffData.setCreateTime(DateUtils.now());
                            busAdjustScore = busMapOrDefault.getAdjustScore();
                        }

                        PerfRepaymentAdjustDto assesMapOrDefault = assesMap.getOrDefault(o, null);
                        if (assesMapOrDefault != null) {
                            if (FormulaUtils.isEqu(FormulaUtils.roundBigDecimal(assesMapOrDefault.getTotalScore(), 2),
                                    FormulaUtils.roundBigDecimal(busAdjustScore, 2))) {
                                return;
                            }
                            bAssessAdjustDiffData.setAssessUnitName(assesMapOrDefault.getUnitName());
                            bAssessAdjustDiffData.setAssessGroupName(assesMapOrDefault.getGroupName());
                            bAssessAdjustDiffData.setAssessUserName(assesMapOrDefault.getUserName());
                            bAssessAdjustDiffData.setAssessRepayRemark(assesMapOrDefault.getRepayRemark());
                            bAssessAdjustDiffData.setBusCustomerName(assesMapOrDefault.getCustomerName());
                            bAssessAdjustDiffData.setBusProvinceName(assesMapOrDefault.getProvinceName());
                            bAssessAdjustDiffData.setBusAccountAge(assesMapOrDefault.getAccountAge());
                            bAssessAdjustDiffData.setBusInternalAssessType(assesMapOrDefault.getInternalAssessType());
                            bAssessAdjustDiffData.setBusServiceName(assesMapOrDefault.getServiceName());
                            bAssessAdjustDiffData.setBusProductType(assesMapOrDefault.getProductType());
                            bAssessAdjustDiffData.setBusEntrustDate(assesMapOrDefault.getEntrustDate());
                            bAssessAdjustDiffData.setAssessSumAdjustScore(assesMapOrDefault.getTotalScore());
                        }
                        BAssessAdjustDiffData adjustDiffData =  bAssessAdjustDiffDataMapper
                                .findAdjustDiffDataById(bAssessAdjustDiffData.getId() == null ? UUIDUtil.getUUID() : bAssessAdjustDiffData.getId());
                        if (adjustDiffData != null) {
                            log.info("==adjustDiffData != null");
                            updateAssessDiffDatas.add(bAssessAdjustDiffData);
                        } else {
                            log.info("==adjustDiffData = null");
                            addBAssessDiffDatas.add(bAssessAdjustDiffData);
                        }
                    });
                }
                try {
                    if (updateAssessDiffDatas.size() > 0) {
                        updateAssessDiffDatas.forEach(bAssessAdjustDiffData -> {
                            log.info("=======bAssessAdjustDiffData==update====");
                            bAssessAdjustDiffDataMapper.updaeDiffData(bAssessAdjustDiffData);
                        });
                        //bAssessAdjustDiffDataMapper.batchUpdate(updateAssessDiffDatas);
                    }
                    if (addBAssessDiffDatas.size() > 0) {
                        log.info("=======bAssessAdjustDiffData==insert====");
                        bAssessAdjustDiffDataMapper.batchInsert(addBAssessDiffDatas);
                    }
                }catch (Exception e){
                    log.info("=======flsh b_assess_adjust_diff_data shibai======"+e.getMessage());
                }

            }
        }catch (Exception e){
            log.info("====saveUserAdjustDiffScore====="+e.getMessage());
        }

    }

    /**
     * 存储电催分值差异
     *
     * @param roundRepayScore
     * @param roundAssessRepayScore
     * @param year
     * @param month
     * @param businessId
     * @param userId
     */
    private void saveUserRepayDiffScore(BigDecimal roundRepayScore, BigDecimal roundAssessRepayScore, Integer year, Integer month,
                                        String businessId, NodeDateDto nodeDateDtoCbc, NodeDateDto nodeDateDtoCbe,
                                        NodeDateDto nodeDateDtoAnt, Long userId) {
        try {
            if (!FormulaUtils.isEqu(roundRepayScore, roundAssessRepayScore)) {
                // 考核库个人还款明细
                List<BAssessDiffData> addBAssessDiffDatas = new ArrayList<>();
                List<BAssessDiffData> updateAssessDiffDatas = new ArrayList<>();
                List<PerfRepaymentDto> perfRepaymentDtos = new ArrayList<>();
                List<AccountRepaymentUserScore> accountRepaymentDtos = new ArrayList<>();
                log.info("mingxi "+Arrays.asList(userId).toString());
                if (businessId.equals("1")) {
                    perfRepaymentDtos = perfRepaymentMapper.getNormalRepayments(year, month, Arrays.asList(userId));
                    accountRepaymentDtos = accountRepaymentCBCMapper.getNormalRepaymentDetails(nodeDateDtoCbc.getStartTime(), nodeDateDtoCbc.getEndTime(), Arrays.asList(userId));
                    log.info("userId ======="+userId);
                    log.info("kaohe geren huankuan mingxi accountRepaymentDtos ======CBC "+accountRepaymentDtos.size());
                }
                if (businessId.equals("2")) {
                    perfRepaymentDtos = perfRepaymentCbeMapper.getNormalRepayments(year, month, Arrays.asList(userId));
                    accountRepaymentDtos = accountRepaymentCBEMapper.getNormalRepaymentDetails(nodeDateDtoCbe.getStartTime(), nodeDateDtoCbe.getEndTime(), Arrays.asList(userId));
                    log.info("kaohe geren huankuan mingxi accountRepaymentDtos ======CBE "+accountRepaymentDtos.size());
                }
                if (businessId.equals("3")) {
                    perfRepaymentDtos = perfRepaymentAntMapper.getNormalRepayments(year, month, Arrays.asList(userId));
                    accountRepaymentDtos = accountRepaymentANTMapper.getNormalRepaymentDetails(nodeDateDtoAnt.getStartTime(), nodeDateDtoAnt.getEndTime(), Arrays.asList(userId));
                    log.info("kaohe geren huankuan mingxi accountRepaymentDtos ======ANT "+accountRepaymentDtos.size());
                }
                Map<Long, PerfRepaymentDto> assesMap = perfRepaymentDtos.stream().collect(Collectors.toMap(PerfRepaymentDto::getId, Function.identity(), (k1, k2) -> k1));
                Map<Long, AccountRepaymentUserScore> busMap = accountRepaymentDtos.stream().collect(Collectors.toMap(AccountRepaymentUserScore::getId, Function.identity(), (k1, k2) -> k1));
                List<Long> repaymentIds = accountRepaymentDtos.stream().map(AccountRepaymentUserScore::getId).collect(Collectors.toList());
                if (!CollectionUtils.isEmpty(repaymentIds)) {
                    List<BAssessDiffData> bAssessDiffDatas = bAssessDiffDataMapper.getDiffDataByRepaymentIds(repaymentIds);
                    Map<Long, BAssessDiffData> bAssessDiffDatasMap = bAssessDiffDatas.stream().collect(Collectors.toMap(BAssessDiffData::getRepaymentId, Function.identity(), (k1, k2) -> k1));
                    repaymentIds.forEach(a -> {
                        BAssessDiffData bAssessDiffData = bAssessDiffDatasMap.get(a);
                        if (bAssessDiffData == null) {
                            bAssessDiffData = new BAssessDiffData();
                            bAssessDiffData.setId(UUIDUtil.getUUID());
                        }
                        AccountRepaymentUserScore busMapOrDefault = busMap.getOrDefault(a, null);
                        PerfRepaymentDto assesMapOrDefault = assesMap.getOrDefault(a, null);
                        BigDecimal busRepayScore = BigDecimal.ZERO;
                        if (busMapOrDefault != null) {
                            bAssessDiffData.setRepaymentId(a);
                            bAssessDiffData.setAssessYear(String.valueOf(year));
                            bAssessDiffData.setAssessMonth(String.valueOf(month));
                            bAssessDiffData.setBusinessId(businessId);
                            bAssessDiffData.setUnitId(busMapOrDefault.getUnitId());
                            bAssessDiffData.setBusUnitName(busMapOrDefault.getUnitName());
                            bAssessDiffData.setGroupId(busMapOrDefault.getUnitId());
                            bAssessDiffData.setBusGroupName(busMapOrDefault.getGroupName());
                            bAssessDiffData.setUserId(busMapOrDefault.getUserId());
                            bAssessDiffData.setBusUserName(busMapOrDefault.getUserName());
                            bAssessDiffData.setBusRepayRemark(busMapOrDefault.getRepayRemark());
                            bAssessDiffData.setBusCustomerName(busMapOrDefault.getCustomerName());
                            bAssessDiffData.setBusProvinceName(busMapOrDefault.getProvinceName());
                            bAssessDiffData.setBusAccountAge(busMapOrDefault.getAccountAge());
                            bAssessDiffData.setBusInternalAssessType(busMapOrDefault.getInternalAssessType());
                            bAssessDiffData.setBusServiceName(busMapOrDefault.getServiceName());
                            bAssessDiffData.setBusProductType(busMapOrDefault.getProductType());
                            bAssessDiffData.setBusEntrustDate(busMapOrDefault.getEntrustDate());
                            bAssessDiffData.setBusSumRepayScore(busMapOrDefault.getRepayScore());
                            bAssessDiffData.setCreateTime(DateUtils.now());
                            busRepayScore = busMapOrDefault.getRepayScore();
                        }
                        if (assesMapOrDefault != null) {
                            if (FormulaUtils.isEqu(FormulaUtils.roundBigDecimal(assesMapOrDefault.getSumRepayScore(), 8),
                                    FormulaUtils.roundBigDecimal(busRepayScore, 8))) {
                                return;
                            }
                            bAssessDiffData.setAssessUnitName(assesMapOrDefault.getUnitName());
                            bAssessDiffData.setAssessGroupName(assesMapOrDefault.getGroupName());
                            bAssessDiffData.setAssessUserName(assesMapOrDefault.getUserName());
                            bAssessDiffData.setAssessRepayRemark(assesMapOrDefault.getRepayRemark());
                            bAssessDiffData.setBusCustomerName(assesMapOrDefault.getCustomerName());
                            bAssessDiffData.setBusProvinceName(assesMapOrDefault.getProvinceName());
                            bAssessDiffData.setBusAccountAge(assesMapOrDefault.getAccountAge());
                            bAssessDiffData.setBusInternalAssessType(assesMapOrDefault.getInternalAssessType());
                            bAssessDiffData.setBusServiceName(assesMapOrDefault.getServiceName());
                            bAssessDiffData.setBusProductType(assesMapOrDefault.getProductType());
                            bAssessDiffData.setBusEntrustDate(assesMapOrDefault.getEntrustDate());
                            bAssessDiffData.setAssessSumRepayScore(assesMapOrDefault.getSumRepayScore());
                        }
                        BAssessDiffData diffData = bAssessDiffDataMapper.findDiffDataById(bAssessDiffData.getId());
                        if (diffData != null) {
                            log.info("diffData != null");
                            updateAssessDiffDatas.add(bAssessDiffData);
                        } else {
                            log.info("diffData == null");
                            addBAssessDiffDatas.add(bAssessDiffData);
                        }
                    });
                }
                if (updateAssessDiffDatas.size() > 0) {
                    updateAssessDiffDatas.forEach(diffData->{
                        bAssessDiffDataMapper.updateDiffData(diffData);
                    });
                    //bAssessDiffDataMapper.batchUpdate(updateAssessDiffDatas);
                }
                if (addBAssessDiffDatas.size() > 0) {
                    bAssessDiffDataMapper.batchInsert(addBAssessDiffDatas);
                }
            }
        }catch (Exception e){
            log.info("===saveUserRepayDiffScore===="+e.getMessage());
        }

    }


    /**
     * 存储电催分值差异
     *
     * @param repayScore
     * @param assessRepayScore
     * @param year
     * @param month
     * @param businessId
     * @param userId
     */
    private void saveUserSupervisorRepayDiffScore(String requestSupervisorResult, BigDecimal repayScore, BigDecimal assessRepayScore, Integer year, Integer month,
                                                  String businessId, NodeDateDto nodeDateDtoCbc, NodeDateDto nodeDateDtoCbe,
                                                  NodeDateDto nodeDateDtoAnt, Long userId, List<String> supervisorIds) {
        try {
            // 获取考核人员配置  返回主管对应组id
            List<String> groupIds = getAssessGroupIds(requestSupervisorResult, userId);
            List<String> supervisorIdsNew = supervisorIds;
            supervisorIdsNew.remove(String.valueOf(userId));
            if (!FormulaUtils.isEqu(repayScore, assessRepayScore) && !CollectionUtils.isEmpty(groupIds)) {
                // todo 存储电催明细差异
                // 考核库个人还款明细
                List<BAssessDiffData> addBAssessDiffDatas = new ArrayList<>();
                List<BAssessDiffData> updateAssessDiffDatas = new ArrayList<>();
                List<PerfRepaymentDto> perfRepaymentDtos = new ArrayList<>();
                List<AccountRepaymentUserScore> accountRepaymentDtos = new ArrayList<>();
                if (businessId.equals("1")) {
                    perfRepaymentDtos = perfRepaymentMapper.getNormalRepaymentsByGroupIds(year, month, groupIds, supervisorIdsNew);
                    accountRepaymentDtos = accountRepaymentCBCMapper.getNormalRepaymentDetailsByGroupIds(nodeDateDtoCbc.getStartTime(),
                            nodeDateDtoCbc.getEndTime(), groupIds, supervisorIdsNew);
                }
                if (businessId.equals("2")) {
                    perfRepaymentDtos = perfRepaymentCbeMapper.getNormalRepaymentsByGroupIds(year, month, groupIds, supervisorIdsNew);
                    accountRepaymentDtos = accountRepaymentCBEMapper.getNormalRepaymentDetailsByGroupIds(nodeDateDtoCbe.getStartTime(),
                            nodeDateDtoCbe.getEndTime(), groupIds, supervisorIdsNew);
                }
                if (businessId.equals("3")) {
                    perfRepaymentDtos = perfRepaymentAntMapper.getNormalRepaymentsByGroupIds(year, month, groupIds, supervisorIdsNew);
                    accountRepaymentDtos = accountRepaymentANTMapper.getNormalRepaymentDetailsByGroupIds(nodeDateDtoAnt.getStartTime(),
                            nodeDateDtoAnt.getEndTime(), groupIds, supervisorIdsNew);
                }
                Map<Long, PerfRepaymentDto> assesMap = perfRepaymentDtos.stream().collect(Collectors.toMap(PerfRepaymentDto::getId, Function.identity(), (k1, k2) -> k1));
                Map<Long, AccountRepaymentUserScore> busMap = accountRepaymentDtos.stream().collect(Collectors.toMap(AccountRepaymentUserScore::getId, Function.identity(), (k1, k2) -> k1));
                List<Long> repaymentIds = accountRepaymentDtos.stream().map(AccountRepaymentUserScore::getId).collect(Collectors.toList());
                if (!CollectionUtils.isEmpty(repaymentIds)) {
                    List<BAssessDiffData> bAssessDiffDatas = bAssessDiffDataMapper.getDiffDataByRepaymentIds(repaymentIds);
                    Map<Long, BAssessDiffData> bAssessDiffDatasMap = bAssessDiffDatas.stream().collect(Collectors.toMap(BAssessDiffData::getRepaymentId, Function.identity(), (k1, k2) -> k1));
                    repaymentIds.forEach(a -> {
                        BAssessDiffData bAssessDiffData = bAssessDiffDatasMap.get(a);
                        if (bAssessDiffData == null) {
                            bAssessDiffData = new BAssessDiffData();
                            bAssessDiffData.setId(UUIDUtil.getUUID());
                        }
                        AccountRepaymentUserScore busMapOrDefault = busMap.getOrDefault(a, null);
                        BigDecimal busRepayScore = BigDecimal.ZERO;
                        if (busMapOrDefault != null) {
                            bAssessDiffData.setRepaymentId(busMapOrDefault.getId());
                            bAssessDiffData.setAssessYear(String.valueOf(year));
                            bAssessDiffData.setAssessMonth(String.valueOf(month));
                            bAssessDiffData.setBusinessId(businessId);
                            bAssessDiffData.setUnitId(busMapOrDefault.getUnitId());
                            bAssessDiffData.setBusUnitName(busMapOrDefault.getUnitName());
                            bAssessDiffData.setGroupId(busMapOrDefault.getGroupId());
                            bAssessDiffData.setBusGroupName(busMapOrDefault.getGroupName());
                            bAssessDiffData.setUserId(busMapOrDefault.getUserId());
                            bAssessDiffData.setBusUserName(busMapOrDefault.getUserName());
                            bAssessDiffData.setBusRepayRemark(busMapOrDefault.getRepayRemark());
                            bAssessDiffData.setBusCustomerName(busMapOrDefault.getCustomerName());
                            bAssessDiffData.setBusProvinceName(busMapOrDefault.getProvinceName());
                            bAssessDiffData.setBusAccountAge(busMapOrDefault.getAccountAge());
                            bAssessDiffData.setBusInternalAssessType(busMapOrDefault.getInternalAssessType());
                            bAssessDiffData.setBusServiceName(busMapOrDefault.getServiceName());
                            bAssessDiffData.setBusProductType(busMapOrDefault.getProductType());
                            bAssessDiffData.setBusEntrustDate(busMapOrDefault.getEntrustDate());
                            bAssessDiffData.setBusSumRepayScore(busMapOrDefault.getRepayScore());
                            bAssessDiffData.setCreateTime(DateUtils.now());
                            busRepayScore = busMapOrDefault.getRepayScore();
                        }
                        PerfRepaymentDto assesMapOrDefault = assesMap.getOrDefault(a, null);
                        if (assesMapOrDefault != null) {
                            if (FormulaUtils.isEqu(FormulaUtils.roundBigDecimal(assesMapOrDefault.getSumRepayScore(), 8),
                                    FormulaUtils.roundBigDecimal(busRepayScore, 8))) {
                                return;
                            }
                            bAssessDiffData.setAssessUnitName(assesMapOrDefault.getUnitName());
                            bAssessDiffData.setAssessGroupName(assesMapOrDefault.getGroupName());
                            bAssessDiffData.setAssessUserName(assesMapOrDefault.getUserName());
                            bAssessDiffData.setAssessRepayRemark(assesMapOrDefault.getRepayRemark());
                            bAssessDiffData.setBusCustomerName(assesMapOrDefault.getCustomerName());
                            bAssessDiffData.setBusProvinceName(assesMapOrDefault.getProvinceName());
                            bAssessDiffData.setBusAccountAge(assesMapOrDefault.getAccountAge());
                            bAssessDiffData.setBusInternalAssessType(assesMapOrDefault.getInternalAssessType());
                            bAssessDiffData.setBusServiceName(assesMapOrDefault.getServiceName());
                            bAssessDiffData.setBusProductType(assesMapOrDefault.getProductType());
                            bAssessDiffData.setBusEntrustDate(assesMapOrDefault.getEntrustDate());
                            bAssessDiffData.setAssessSumRepayScore(assesMapOrDefault.getSumRepayScore());
                        }
                        BAssessDiffData bAssessDiffData1 = bAssessDiffDataMapper.findDiffDataById(bAssessDiffData.getId());
                        if (bAssessDiffData1 != null) {
                            updateAssessDiffDatas.add(bAssessDiffData);
                        } else {
                            addBAssessDiffDatas.add(bAssessDiffData);
                        }
                    });
                }
                if (updateAssessDiffDatas.size() > 0) {
                    updateAssessDiffDatas.forEach(diffData->{
                        bAssessDiffDataMapper.updateDiffData(diffData);
                    });
                    //bAssessDiffDataMapper.batchUpdate(updateAssessDiffDatas);
                }
                if (addBAssessDiffDatas.size() > 0) {
                    bAssessDiffDataMapper.batchInsert(addBAssessDiffDatas);
                }
            }
        }catch (Exception e){
            log.info("====saveUserSupervisorRepayDiffScore==="+e.getMessage());
        }
    }

    /**
     * 切分查询
     * @return
     */
    private List<BusinessScoreDto> queryOperator(List<Long> userIds, String startTime, String endTime, Integer year, Integer month, Boolean isAdjust) {
        int batchSize = 50; // 切割大小
        List<BusinessScoreDto> allList = new ArrayList<>();
        List<List<Long>> newList = Lists.partition(userIds, batchSize);
        newList.forEach(o -> {
            List<BusinessScoreDto> list = new ArrayList<>();
            if (isAdjust) {
                //还款调整分值明细
                list = accountRepaymentANTMapper.getANTNormalAdjustScoreDetail(year, month, o);
            } else {
                //电催分值明细
                list = accountRepaymentANTMapper.getNormalRepaymentDetail(startTime, endTime, o);
            }
            allList.addAll(list); // 将当前批次的结果添加到总结果列表中
        });
        return allList;
    }


    /**
     * 处理主管团队分值
     * @param userId
     * @param startTime
     * @param endTime
     * @return
     */
    private BigDecimal handleCBESuperVisorGroupScore(Long userId, String seatResult,
                                                     String startTime, String endTime, String requestSupervisorResult, List<String> supervisorIds) {
        // 获取考核人员配置  返回主管对应组id
        List<String> groupIds = getAssessGroupIds(requestSupervisorResult, userId);
        List<String> supervisorIdsNew = supervisorIds;
        supervisorIdsNew.remove(String.valueOf(userId));
        BusinessGroupScoreDto groupScore = null;
        // 以组为维度 查询所在组分值加起来的和
        if (!CollectionUtils.isEmpty(groupIds)) {
            groupScore = accountRepaymentCBEMapper.getGroupRepaymentDetail(startTime, endTime, groupIds, supervisorIdsNew);
        }
        BigDecimal repayScore = BigDecimal.ZERO;
        if (groupScore != null) {
            repayScore = groupScore.getSumRepayScore();
        }
        return FormulaUtils.calcAdd(repayScore, getSupervisorSeatScore(seatResult, userId) == null ? BigDecimal.ZERO
                : getSupervisorSeatScore(seatResult, userId));
    }

    /**
     * 处理主管团队分值
     * @param userId
     * @param startTime
     * @param endTime
     * @return
     */
    private BigDecimal handleANTSuperVisorGroupScore(Long userId, String startTime, String endTime, String requestSupervisorResult, List<String> supervisorIds) {
        // 获取考核人员配置  返回主管对应组id
        List<String> groupIds = getAssessGroupIds(requestSupervisorResult, userId);
        List<String> supervisorIdsNew = supervisorIds;
        supervisorIdsNew.remove(String.valueOf(userId));
        BusinessGroupScoreDto groupScore = null;
        // 以组为维度 查询所在组分值加起来的和
        if (!CollectionUtils.isEmpty(groupIds)) {
            groupScore = accountRepaymentANTMapper.getGroupRepaymentDetail(startTime, endTime, groupIds, supervisorIdsNew);
        }
        BigDecimal repayScore = BigDecimal.ZERO;
        if (groupScore != null) {
            repayScore = groupScore.getSumRepayScore();
        }
        return repayScore;
    }

    /**
     * 处理经理团队还款调整分值
     *
     * @param year
     * @param month
     */
    private AdjustObversionScoreDto handleManagerAdjustObversionGroupScore(Integer year, Integer month, Long userId, String businessId,
                                                                           List<String> managerIds, List<UserCountFeeRateDto> userCountFeeRates,
                                                                           List<V3UserManagerAdjustScoreDto> v3UserManagerAdjustScoreDtoList, List<String> groupIds) {
        try {
            NodeDateDto dateDto = NodeDateUtils.getNodeDateDto(year, month, Integer.valueOf(businessId));
            if (CollectionUtils.isEmpty(v3UserManagerAdjustScoreDtoList)) {
                return new AdjustObversionScoreDto();
            }
            Date startDate = DateUtils.dateTime(DateUtils.YYYY_MM_DD, dateDto.getStartTime());
            Date date = DateUtils.dateTime(DateUtils.YYYY_MM_DD, dateDto.getEndTime());
            Date endDate = DateUtils.addDays(date, 1);
            // 当前考核年月调整分值
            List<V3UserManagerAdjustScoreDto> currentList = v3UserManagerAdjustScoreDtoList.stream().filter(o ->
                    o.getAddTime().after(startDate) && o.getAddTime().before(endDate)).collect(Collectors.toList());
            // 历史考核年月调整分值
            List<V3UserManagerAdjustScoreDto> historyList = v3UserManagerAdjustScoreDtoList.stream().filter(o ->
                    o.getAddTime().before(startDate)).collect(Collectors.toList());
            // 以考核年月为key   方便查询考核人员配置
            Map<String, List<V3UserManagerAdjustScoreDto>> historyDateMap = historyList.stream().collect(Collectors.groupingBy(V3UserManagerAdjustScoreDto::getYearMonth));
            BigDecimal totalScore = BigDecimal.ZERO;
            AdjustObversionScoreDto adjustObversionScoreDto = new AdjustObversionScoreDto();
            List<V3UserManagerAdjustScoreDto> newAdjustScoreList = new ArrayList<>();
            for (String key : historyDateMap.keySet()) {
                String[] yearMonth = key.split("-");
                // 历史考核年月对应组别所有经理
                List<AssessEmployeeThisGroupDto> assessEmployeeThisGroupDtoList = getAssessEmployeeThisGroupDto(Integer.valueOf(yearMonth[0]), Integer.valueOf(yearMonth[1]), businessId);
                List<V3UserManagerAdjustScoreDto> adjustScoreDtos = historyDateMap.get(key);
                for (AssessEmployeeThisGroupDto employeeThisGroupDto : assessEmployeeThisGroupDtoList) {
                    for (V3UserManagerAdjustScoreDto adjustScoreDto : adjustScoreDtos) {
                        if (adjustScoreDto.getGroupId().equals(employeeThisGroupDto.getGroupId())) {
                            // todo boolean 查询接口当前经理历史岗位  判断条件 当时还款归属人是当前经理并且当时经理的职级不是经理
                            if (String.valueOf(userId).equals(employeeThisGroupDto.getManageUserId())
                                    || String.valueOf(userId).equals(employeeThisGroupDto.getChargeUserId())
                                    || (userId.equals(adjustScoreDto.getUserId()))) {
                                if(businessId.equals("1") || businessId.equals("2")){
                                    BigDecimal tScore =  adjustScoreDto.getAdjustTotalScore();
                                    if(tScore == null){
                                        tScore = BigDecimal.ZERO;
                                    }
                                    totalScore = FormulaUtils.calcAdd(tScore, totalScore  == null ? BigDecimal.ZERO : totalScore);
                                }else{
                                    BigDecimal obversionRate = userCountFeeRateService.getObversionRate(null, adjustScoreDto, userCountFeeRates);
                                    if(adjustScoreDto.getAdjustTotalScore() != null){
                                        totalScore = FormulaUtils.calcRate(adjustScoreDto.getAdjustTotalScore(), obversionRate);
                                    }
                                }
                                adjustScoreDto.setAdjustObversionScore(totalScore);
                                newAdjustScoreList.add(adjustScoreDto);
                            }
                        }
                    }
                }
            }
            List<String> ids = managerIds;
            ids.remove(String.valueOf(userId));
            for (V3UserManagerAdjustScoreDto v3UserAdjustScoreDto : currentList) {
                // 去掉其他人的调整分值
                if (!ids.contains(String.valueOf(v3UserAdjustScoreDto.getUserId())) && groupIds.contains(String.valueOf(v3UserAdjustScoreDto.getGroupId()))) {
                    // 调整分值总计
                    BigDecimal tScore;
                    if(businessId.equals("1") || businessId.equals("2")){
                        tScore =  v3UserAdjustScoreDto.getAdjustTotalScore();
                        if(tScore == null){
                            tScore = BigDecimal.ZERO;
                        }
                    }else{
                       // BigDecimal obversionRate = userCountFeeRateService.getObversionRate(null, v3UserAdjustScoreDto, userCountFeeRates);
                        if(v3UserAdjustScoreDto.getAdjustTotalScore() != null){
                            tScore = v3UserAdjustScoreDto.getAdjustTotalScore();
                            //FormulaUtils.calcRate(v3UserAdjustScoreDto.getAdjustTotalScore(), obversionRate);
                        }else {
                            tScore = BigDecimal.ZERO;
                        }
                    }
                    totalScore = FormulaUtils.calcAdd(tScore, totalScore == null ? BigDecimal.ZERO : totalScore);
                    v3UserAdjustScoreDto.setAdjustObversionScore(tScore);
                    newAdjustScoreList.add(v3UserAdjustScoreDto);
                }
            }
            log.info("=====totalScore========="+totalScore.toString());
            adjustObversionScoreDto.setAdjustObversionScore(totalScore);
            adjustObversionScoreDto.setNewAdjustScoreList(newAdjustScoreList);
            return adjustObversionScoreDto;
        }catch (Exception e){
            log.info("=======handleManagerAdjustObversionGroupScore========"+e.getMessage());
            return new AdjustObversionScoreDto();
        }
    }

    /**
     * 获取所有折算调整数据
     *
     * @param bAssessAdjustDiffDatas
     * @param adjustScoreDto
     * @param year
     * @param month
     * @param businessId
     * @return
     */
    private List<BAssessAdjustDiffData> getBAssessAdjustDiffList(List<BAssessAdjustDiffData> bAssessAdjustDiffDatas,
                                                                 V3UserManagerAdjustScoreDto adjustScoreDto,
                                                                 Integer year, Integer month, String businessId) {
        BAssessAdjustDiffData bAssessAdjustDiffData = bAssessAdjustDiffDataMapper.getDiffDataByAdjustId(adjustScoreDto.getId());
        if (bAssessAdjustDiffData == null) {
            bAssessAdjustDiffData = new BAssessAdjustDiffData();
        }
        bAssessAdjustDiffData.setAssessYear(String.valueOf(year));
        bAssessAdjustDiffData.setAssessMonth(String.valueOf(month));
        bAssessAdjustDiffData.setBusinessId(businessId);
        bAssessAdjustDiffData.setAdjustId(adjustScoreDto.getId());
        bAssessAdjustDiffData.setUnitId(adjustScoreDto.getUnitId());
        bAssessAdjustDiffData.setBusUnitName(adjustScoreDto.getUnitName());
        bAssessAdjustDiffData.setGroupId(adjustScoreDto.getUnitId());
        bAssessAdjustDiffData.setBusGroupName(adjustScoreDto.getGroupName());
        bAssessAdjustDiffData.setUserId(adjustScoreDto.getUserId());
        bAssessAdjustDiffData.setBusUserName(adjustScoreDto.getUserName());
        bAssessAdjustDiffData.setBusRepayRemark(adjustScoreDto.getRepayRemark());
        bAssessAdjustDiffData.setCreateTime(DateUtils.now());
        bAssessAdjustDiffDatas.add(bAssessAdjustDiffData);
        return bAssessAdjustDiffDatas;
    }


    /**
     * 处理主管团队还款调整分值
     *
     * @param year
     * @param month
     */
    private BigDecimal handleANTSuperVisorAdjustGroupScore(Integer year, Integer month, Long userId, String businessId, String requestSupervisorResult, List<String> supervisorIds) {
        try {
            BigDecimal totalScore = BigDecimal.ZERO;
            // 获取考核人员配置  返回主管对应组id
            List<String> groupIds = getAssessGroupIds(requestSupervisorResult, userId);
            List<V3UserAdjustScoreDto> v3UserAdjustScoreDtoList = new ArrayList<>();
            List<V3UserAdjustScoreDto> currentList = new ArrayList<>();
            List<V3UserAdjustScoreDto> historyList = new ArrayList<>();
            if (!CollectionUtils.isEmpty(groupIds)) {
                // 调整分值
                v3UserAdjustScoreDtoList = accountRepaymentANTMapper.getANTUserAdjustScoreDetail(year, month, groupIds);
            }
            NodeDateDto dateDto = NodeDateUtils.getNodeDateDto(year, month, Integer.valueOf(businessId));
            Date startDate = DateUtils.dateTime(DateUtils.YYYY_MM_DD, dateDto.getStartTime());
            Date date = DateUtils.dateTime(DateUtils.YYYY_MM_DD, dateDto.getEndTime());
            Date endDate = DateUtils.addDays(date, 1);
            if (!CollectionUtils.isEmpty(v3UserAdjustScoreDtoList)) {
                // 当前考核年月调整分值
                currentList = v3UserAdjustScoreDtoList.stream().filter(o ->
                        o.getAddTime().after(startDate) && o.getAddTime().before(endDate)).collect(Collectors.toList());
                // 历史考核年月调整分值
                historyList = v3UserAdjustScoreDtoList.stream().filter(o -> o.getAddTime().before(startDate)).collect(Collectors.toList());
            }
            // 以考核年月为key   方便查询考核人员配置
            Map<String, List<V3UserAdjustScoreDto>> historyDateMap = historyList.stream().collect(Collectors.groupingBy(V3UserAdjustScoreDto::getYearMonth));
            for (String key : historyDateMap.keySet()) {
                String[] yearMonth = key.split("-");
                // 当前考核年月对应组别所有主管和经理
                List<AssessEmployeeThisGroupDto> assessEmployeeThisGroupDtoList = getAssessEmployeeThisGroupDto(Integer.valueOf(yearMonth[0]), Integer.valueOf(yearMonth[1]), businessId);
                List<V3UserAdjustScoreDto> adjustScoreDtos = historyDateMap.get(key);
                for (AssessEmployeeThisGroupDto employeeThisGroupDto : assessEmployeeThisGroupDtoList) {
                    for (V3UserAdjustScoreDto adjustScoreDto : adjustScoreDtos) {
                        if (adjustScoreDto.getGroupId().equals(employeeThisGroupDto.getGroupId()) && StringUtils.isNotEmpty(employeeThisGroupDto.getChargeUserId())) {
                            if (employeeThisGroupDto.getChargeUserId().equals(String.valueOf(userId))) {
                                if(adjustScoreDto.getTotalScore() != null){
                                    totalScore = FormulaUtils.calcAdd(adjustScoreDto.getTotalScore(), totalScore == null ? BigDecimal.ZERO : totalScore );
                                }else {
                                    totalScore = totalScore;
                                }
                            }
                        }
                    }
                }
            }
            List<String> ids = supervisorIds;
            ids.remove(String.valueOf(userId));
            for (V3UserAdjustScoreDto v3UserAdjustScoreDto : currentList) {
                // 去掉其他人的调整分值
                if (!ids.contains(String.valueOf(v3UserAdjustScoreDto.getUserId())) && groupIds.contains(String.valueOf(v3UserAdjustScoreDto.getGroupId()))) {
                    if(v3UserAdjustScoreDto.getTotalScore() != null){
                        totalScore = FormulaUtils.calcAdd(totalScore == null ? BigDecimal.ZERO : totalScore, v3UserAdjustScoreDto.getTotalScore());
                    }
                }
            }
            return totalScore;
        }catch (Exception e){
            log.info("====handleANTSuperVisorAdjustGroupScore====="+e.getMessage());
            return BigDecimal.ZERO;
        }
    }

    /**
     * 处理主管团队还款调整分值
     *
     * @param year
     * @param month
     */
    private BigDecimal handleCBESuperVisorAdjustGroupScore(Integer year, Integer month, Long userId, String businessId, String requestSupervisorResult, List<String> supervisorIds) {
        BigDecimal totalScore = BigDecimal.ZERO;
        // 获取考核人员配置  返回主管对应组id
        List<String> groupIds = getAssessGroupIds(requestSupervisorResult, userId);
        List<V3UserAdjustScoreDto> v3UserAdjustScoreDtoList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(groupIds)) {
            v3UserAdjustScoreDtoList = accountRepaymentAdjustCBEMapper.getCBEUserAdjustScoreDetail(year, month, groupIds);
            //将V3库切换到 只读库
            //v3UserAdjustScoreDtoList = accountRepaymentAdjustV3Mapper.getCBEUserAdjustScoreDetail(year, month, groupIds);
        }
        NodeDateDto dateDto = NodeDateUtils.getNodeDateDto(year, month, Integer.valueOf(businessId));
        Date startDate = DateUtils.dateTime(DateUtils.YYYY_MM_DD, dateDto.getStartTime());
        Date date = DateUtils.dateTime(DateUtils.YYYY_MM_DD, dateDto.getEndTime());
        Date endDate = DateUtils.addDays(date, 1);
        // 当前考核年月调整分值
        List<V3UserAdjustScoreDto> currentList = new ArrayList<>();
        List<V3UserAdjustScoreDto> historyList = new ArrayList<>();
        if (!CollectionUtils.isEmpty(v3UserAdjustScoreDtoList)) {
            currentList = v3UserAdjustScoreDtoList.stream().filter(o ->
                    o.getAddTime().after(startDate) && o.getAddTime().before(endDate)).collect(Collectors.toList());
            // 历史考核年月调整分值
            historyList = v3UserAdjustScoreDtoList.stream().filter(o ->
                    o.getAddTime().before(startDate)).collect(Collectors.toList());
        }
        // 以考核年月为key   方便查询考核人员配置
        Map<String, List<V3UserAdjustScoreDto>> historyDateMap = historyList.stream().collect(Collectors.groupingBy(V3UserAdjustScoreDto::getYearMonth));
        for (String key : historyDateMap.keySet()) {
            String[] yearMonth = key.split("-");
            // 当前考核年月对应组别所有主管和经理
            List<AssessEmployeeThisGroupDto> assessEmployeeThisGroupDtoList = getAssessEmployeeThisGroupDto(Integer.valueOf(yearMonth[0]), Integer.valueOf(yearMonth[1]), businessId);
            List<V3UserAdjustScoreDto> adjustScoreDtos = historyDateMap.get(key);
            for (AssessEmployeeThisGroupDto employeeThisGroupDto : assessEmployeeThisGroupDtoList) {
                for (V3UserAdjustScoreDto adjustScoreDto : adjustScoreDtos) {
                    if (adjustScoreDto.getGroupId().equals(employeeThisGroupDto.getGroupId())) {
                        if (String.valueOf(userId).equals(employeeThisGroupDto.getChargeUserId()) || String.valueOf(userId).equals(employeeThisGroupDto.getManageUserId())) {
                            totalScore = FormulaUtils.calcAdd(adjustScoreDto.getTotalScore() == null ? BigDecimal.ZERO : adjustScoreDto.getTotalScore(), totalScore);
                        }
                    }
                }
            }
        }
        List<String> ids = supervisorIds;
        ids.remove(String.valueOf(userId));
        for (V3UserAdjustScoreDto v3UserAdjustScoreDto : currentList) {
            // 去掉其他人的调整分值
            if (!ids.contains(String.valueOf(v3UserAdjustScoreDto.getUserId())) && groupIds.contains(String.valueOf(v3UserAdjustScoreDto.getGroupId()))) {
                totalScore = FormulaUtils.calcAdd(totalScore == null ? BigDecimal.ZERO : totalScore,
                        v3UserAdjustScoreDto.getTotalScore() == null ? BigDecimal.ZERO : v3UserAdjustScoreDto.getTotalScore());
            }
        }
        return totalScore;
    }

    /**
     * 获取组内员工的坐席分值
     *
     * @param year
     * @param month
     * @param businessId
     * @return
     */
    private String getSeatScore(Integer year, Integer month, String businessId) {
        Map<String, Object> param = new HashMap<>();
        param.put("assessYear", year);
        param.put("assessMonth", month);
        param.put("businessType", businessId);
        return HttpRequest.post(seatApi).
                header("businessType", "1").
                header("base-system-feign-client-key", "baseSystem@Key").
                header("userId", "-1").body(JSON.toJSONString(param)).execute().body();
    }

    private BigDecimal getPersonalSeatResult(String result, String userId) {
        Map map = FastJSONHelper.deserializeMap(JSON.toJSONString(JSON.parseObject(result).get("data")));
        JSONArray dataArray = JSONArray.parseArray(JSON.toJSONString(map.get(userId)));
        if (dataArray == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal score = BigDecimal.ZERO;
        for (int i = 0; i < dataArray.size(); i++) {
            JSONObject jsonObject = dataArray.getJSONObject(i);
            if (jsonObject.getString("userId").equals(userId) && jsonObject.get("seatScore") != null) {
                score = FormulaUtils.calcAdd(score, new BigDecimal(String.valueOf(jsonObject.get("seatScore"))));
            }
        }
        return score;
    }

    /**
     * 查询考核人员配置组别对应的责任主管责任经理
     *
     * @param year
     * @param month
     * @param businessId
     * @return
     */
    private List<AssessEmployeeThisGroupDto> getAssessEmployeeThisGroupDto(Integer year, Integer month, String businessId) {
        String key = String.join("assessEmployeeThisGroupDtoList", String.valueOf(year), String.valueOf(month), businessId);
        String assessEmployeeThisGroupDtoList = redisTemplate.opsForValue().get(key);
        if (assessEmployeeThisGroupDtoList == null) {
            Map<String, Object> param = new HashMap<>();
            param.put("assessYear", year);
            param.put("assessMonth", month);
            param.put("businessType", businessId);
            System.out.println(year + "/" + month + "/" + businessId);
            String result = HttpRequest.post(assessEmployeeThisGroupDto).
                    header("businessType", businessId).
                    header("base-system-feign-client-key", "baseSystem@Key").
                    header("userId", "-1").body(JSON.toJSONString(param)).execute().body();
            assessEmployeeThisGroupDtoList = JSON.toJSONString(JSON.parseObject(result).get("data"));
            // 将返回信息缓存
            redisTemplate.opsForValue().set(key, JSON.toJSONString(JSON.parseObject(result).get("data")), 10, TimeUnit.MINUTES);
        }
        JSONArray jsonArray = JSONArray.parseArray(assessEmployeeThisGroupDtoList);
        List<AssessEmployeeThisGroupDto> list = JSONObject.parseArray(jsonArray.toJSONString(), AssessEmployeeThisGroupDto.class);
        return list;
    }

    /**
     * 获取考核人员配置，返回groupId
     *
     * @param year
     * @param month
     * @param businessId
     * @return
     */
    private String getAssessMemberConf(Integer year, Integer month, String businessId, String organizationRoleId) {
        Map<String, Object> param = new HashMap<>();
        param.put("assessYear", year);
        param.put("assessMonth", month);
        param.put("businessType", businessId);
        param.put("organizationRoleId", organizationRoleId);
        return HttpRequest.post(assessMemberConfApi).
                header("businessType", businessId).
                header("base-system-feign-client-key", "baseSystem@Key").
                header("userId", "-1").body(JSON.toJSONString(param)).execute().body();
    }

    /**
     * 查询主管个人坐席分值
     *
     * @param year
     * @param month
     * @param businessId
     * @param userIds
     * @return
     */
    private String getSeatScoreManageByUserDtoMap(Integer year, Integer month, String businessId, List<Long> userIds) {
        Map<String, Object> param = new HashMap<>();
        param.put("assessYear", year);
        param.put("assessMonth", month);
        param.put("businessType", businessId);
        param.put("userIds", userIds);
        String result = HttpRequest.post(getSeatScoreManageByUserDtoMap).
                header("businessType", businessId).
                header("base-system-feign-client-key", "baseSystem@Key").
                header("userId", "-1").body(JSON.toJSONString(param)).execute().body();
        return result;
    }

    private BigDecimal getSupervisorSeatScore(String result, Long userId) {
        Map map = FastJSONHelper.deserializeMap(JSON.toJSONString(JSON.parseObject(result).get("data")));
        JSONArray dataArray = JSONArray.parseArray(JSON.toJSONString(map.get(userId)));
        if (dataArray == null) {
            return BigDecimal.ZERO;
        }
        BigDecimal score = BigDecimal.ZERO;
        for (int i = 0; i < dataArray.size(); i++) {
            JSONObject jsonObject = dataArray.getJSONObject(i);
            if (jsonObject.get("seatScore") != null) {
                score = FormulaUtils.calcAdd(score == null ? BigDecimal.ZERO : score, new BigDecimal(String.valueOf(jsonObject.get("seatScore"))));
            }
        }
        return score;
    }


    /**
     * 获取所负责的组
     *
     * @param result
     * @param userId
     * @return
     */
    private List<String> getAssessGroupIds(String result, Long userId) {
        Map map = FastJSONHelper.deserializeMap(JSON.toJSONString(JSON.parseObject(result).get("data")));
        JSONArray dataArray = JSONArray.parseArray(JSON.toJSONString(map.get(userId)));
        if (dataArray == null) {
            return new ArrayList<>();
        }
        List<String> groupIds = Lists.newArrayList();
        for (int i = 0; i < dataArray.size(); i++) {
            JSONObject jsonObject = dataArray.getJSONObject(i);
            if (jsonObject.get("groupId") != null) {
                groupIds.add(jsonObject.get("groupId").toString());
            }
        }
        return groupIds;
    }

    /**
     * 获取考核人员配置，查询考核人员配置所有责任主管
     *
     * @param year
     * @param month
     * @param businessId
     * @param organizationRoleId 信控主管44 信控经理43
     * @return
     */
    private List<String> getAssessManageMemberConf(Integer year, Integer month, String businessId, String organizationRoleId) {
        Map<String, Object> param = new HashMap<>();
        param.put("assessYear", year);
        param.put("assessMonth", month);
        param.put("businessType", businessId);
        param.put("organizationRoleId", organizationRoleId);
        String result = HttpRequest.post(assessMemberManageConfApi).
                header("businessType", businessId).
                header("base-system-feign-client-key", "baseSystem@Key").
                header("userId", "-1").body(JSON.toJSONString(param)).execute().body();
        JSONArray jsonArray = JSONArray.parseArray(JSON.toJSONString(JSON.parseObject(result).get("data")));
        List<String> list = JSONObject.parseArray(jsonArray.toJSONString(), String.class);
        return list;
    }

    @Override
    public ResponseInfo saveUserCount(String year, String month, String businessId) {
        NodeDateDto nodeDateDtoUser = NodeDateUtils.getNodeDateDto(Integer.valueOf(year), Integer.valueOf(month));
        List<BAssessDataSum> bAssessDataSums = bAssessDataSumMapper.selectBusinessScore(businessId, year, month);
        BAssessDataSum bAssessDataSum = null;
        if(bAssessDataSums.size()>0){
            bAssessDataSum = bAssessDataSums.get(0);
        }
        if (bAssessDataSum == null) {
            bAssessDataSum = new BAssessDataSum();
            bAssessDataSum.setId( UUIDUtil.getUUID());
            bAssessDataSum.setBusinessId(Long.valueOf(businessId));
            bAssessDataSum.setYear(year);
            bAssessDataSum.setMonth(month);
            bAssessDataSum.setCreateTime(DateUtils.now());
        }
        if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBC.getCode())) {
            //目前公司在职人员
            Integer businessJobCbcQuantity = cbfUserMapper.getJobUserQuantity(1840);
            //考核月内 离职人员数
            Integer businessJobCbcQuitQuantity = cbfUserMapper.getQuitUserQuantity(nodeDateDtoUser.getStartTime(), nodeDateDtoUser.getEndTime(), 1840);
            bAssessDataSum.setSumActiveStaff(businessJobCbcQuantity);
            bAssessDataSum.setSumDimission(businessJobCbcQuitQuantity);
        }
        if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_CBE.getCode())) {
            Integer businessJobCbeQuantity = cbfUserMapper.getJobUserQuantity(1303);
            Integer businessJobCbeQuitQuantity = cbfUserMapper.getQuitUserQuantity(nodeDateDtoUser.getStartTime(), nodeDateDtoUser.getEndTime(), 1303);
            bAssessDataSum.setSumActiveStaff(businessJobCbeQuantity);
            bAssessDataSum.setSumDimission(businessJobCbeQuitQuantity);
        }
        if (businessId.equals(BussinessTypeEnum.SYSTEM_PLATE_CODE_ANT.getCode())) {
            Integer businessJobAntQuantity = cbfUserMapper.getJobUserQuantity(4237);
            Integer businessJobAntQuitQuantity = cbfUserMapper.getQuitUserQuantity(nodeDateDtoUser.getStartTime(), nodeDateDtoUser.getEndTime(), 4237);
            bAssessDataSum.setSumActiveStaff(businessJobAntQuantity);
            bAssessDataSum.setSumDimission(businessJobAntQuitQuantity);
        }
        try {
            BAssessDataSum findBAssessDataSum = bAssessDataSumMapper.findById(bAssessDataSum.getId());
            batchInsertSealUserList(Integer.valueOf(businessId), Integer.valueOf(year), Integer.valueOf(month), nodeDateDtoUser.getStartTime(), nodeDateDtoUser.getEndTime());
            int count ;
            if(findBAssessDataSum == null){
                count =  bAssessDataSumMapper.insert(bAssessDataSum);
                return new ResponseInfo(true, "不存在汇总，插入成功");
            }else{
                bAssessDataSumMapper.update(bAssessDataSum);
                return new ResponseInfo(true, "已存在汇总，修改成功");
            }
        }catch (Exception e){
            log.info("======cunchu huamingce yichang======="+e.getMessage());
            return new ResponseInfo(false, "发生异常");
        }
    }

    @Override
    public ResponseInfo repaymentSumScore(String year, String month, String businessId, Integer orgRoleId) {
        List<BAssessDataSumDto> bAssessDataSumDtos = new ArrayList<>();
        switch (orgRoleId) {
            case 1:
                bAssessDataSumDtos = bAssessDataCollectorSumMapper.getBAssessDataSumDtos(Integer.valueOf(year), Integer.valueOf(month), businessId);
                break;
            case 2:
                bAssessDataSumDtos = bAssessDataSupervisorSumMapper.getBAssessDataSumDtos(Integer.valueOf(year), Integer.valueOf(month), businessId);
                break;
            case 3:
                bAssessDataSumDtos = bAssessDataManagerSumMapper.getBAssessDataSumDtos(Integer.valueOf(year), Integer.valueOf(month), businessId);
                break;
        }
        return new ResponseInfo(true, bAssessDataSumDtos);
    }

    /**
     * 获取还款差异明细
     *
     * @param year
     * @param month
     * @param businessId
     * @param orgRoleId
     * @param userId
     * @param groupId
     * @return
     */
    private AssesRepaymentDiffScoreDto getRepaymentDiff(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId) {
        AssesRepaymentDiffScoreDto assesRepaymentDiffScoreDto = new AssesRepaymentDiffScoreDto();
        List<BAssessDiffData> list = new ArrayList<>();
        if (orgRoleId == 1) {
            list = bAssessDiffDataMapper.getDiffDataByDateAndUser(Integer.valueOf(year), Integer.valueOf(month), businessId, userId);
        }
        if (orgRoleId == 2) {
            // 获取考核人员配置  返回主管对应组id 主管
            String requestSupervisorResult = getAssessMemberConf(Integer.valueOf(year), Integer.valueOf(month), businessId, "44");
            // 获取考核人员配置  返回主管对应组id
            List<String> SupervisorGoupIds = getAssessGroupIds(requestSupervisorResult, userId);
            list = bAssessDiffDataMapper.getDiffDataByDateAndGroup(Integer.valueOf(year), Integer.valueOf(month), businessId, SupervisorGoupIds);
        }
        if (orgRoleId == 3) {
            // 获取考核人员配置  返回对应组id  经理
            String requestManageResult = getAssessMemberConf(Integer.valueOf(year), Integer.valueOf(month), businessId, "43");
            // 获取考核人员配置  返回经理对应组id
            List<String> manageGroupIds = getAssessGroupIds(requestManageResult, userId);
            list = bAssessDiffDataMapper.getDiffDataByDateAndGroup(Integer.valueOf(year), Integer.valueOf(month), businessId, manageGroupIds);
        }

        Set<ValidFieldDto> validField = new HashSet<>();
        ValidFieldDto validFieldDto = new ValidFieldDto();
        validFieldDto.setProps("id");
        validFieldDto.setLabel("还款id");
        validFieldDto.setSort(1);
        validField.add(validFieldDto);
        if (list.size() > 0) {
            List<AssesRepaymentScoreDetailDto> assesRepaymentScoreDetailDtos = new ArrayList<>();
            list.forEach(o -> {
                AssesRepaymentScoreDetailDto assesRepaymentScoreDetailDto = new AssesRepaymentScoreDetailDto();
                assesRepaymentScoreDetailDto.setId(String.valueOf(o.getRepaymentId()));
                BigDecimal busSumRepayScore = o.getBusSumRepayScore() == null ? BigDecimal.ZERO : o.getBusSumRepayScore();
                BigDecimal assessSumRepayScore = o.getAssessSumRepayScore() == null ? BigDecimal.ZERO : o.getAssessSumRepayScore();
                if (!FormulaUtils.isEqu(busSumRepayScore, assessSumRepayScore)) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("repayScore");
                    validFieldDtos.setLabel("电催分值");
                    validFieldDtos.setSort(6);
                    validField.add(validFieldDtos);
                    String repayScore = StringUtils.join(FormulaUtils.round(busSumRepayScore, 2),
                            "/", FormulaUtils.round(assessSumRepayScore, 2));
                    assesRepaymentScoreDetailDto.setRepayScore(repayScore);
                }
                BigDecimal busSumObversionScore = o.getBusSumObversionScore() == null ? BigDecimal.ZERO : o.getBusSumObversionScore();
                BigDecimal assessSumObversionScore = o.getAssessSumObversionScore() == null ? BigDecimal.ZERO : o.getAssessSumObversionScore();
                if (!FormulaUtils.isEqu(busSumObversionScore, assessSumObversionScore)) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("obversionScore");
                    validFieldDtos.setLabel("折算分值");
                    validFieldDtos.setSort(7);
                    validField.add(validFieldDtos);
                    String obversionScore = StringUtils.join(FormulaUtils.round(busSumObversionScore, 2),
                            "/", FormulaUtils.round(assessSumObversionScore, 2));
                    assesRepaymentScoreDetailDto.setObversionScore(obversionScore);
                }
                if (!SpringUtils.comparStr(o.getBusUnitName(), o.getAssessUnitName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("unitName");
                    validFieldDtos.setLabel("经营单位");
                    validFieldDtos.setSort(2);
                    validField.add(validFieldDtos);
                }
                String unitName = StringUtils.join(o.getBusUnitName(), "/", o.getAssessUnitName());
                assesRepaymentScoreDetailDto.setUnitName(unitName);
                if (!SpringUtils.comparStr(o.getBusGroupName(), o.getAssessGroupName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("groupName");
                    validFieldDtos.setLabel("组别");
                    validFieldDtos.setSort(3);
                    validField.add(validFieldDtos);
                }
                String groupName = StringUtils.join(o.getBusGroupName(), "/", o.getAssessGroupName());
                assesRepaymentScoreDetailDto.setGroupName(groupName);

                if (!SpringUtils.comparStr(o.getBusUserName(), o.getAssessUserName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("userName");
                    validFieldDtos.setLabel("信控员");
                    validFieldDtos.setSort(4);
                    validField.add(validFieldDtos);
                }
                String userName = StringUtils.join(o.getBusUserName(), "/", o.getAssessUserName());
                assesRepaymentScoreDetailDto.setUserName(userName);

                if (!SpringUtils.comparStr(o.getBusRepayRemark(), o.getAssessRepayRemark())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("repayRemark");
                    validFieldDtos.setLabel("还款说明");
                    validFieldDtos.setSort(5);
                    validField.add(validFieldDtos);
                }
                String repayRemark = StringUtils.join(o.getBusRepayRemark(), "/", o.getAssessRepayRemark());
                assesRepaymentScoreDetailDto.setRepayRemark(repayRemark);

                String customerName = StringUtils.join(o.getBusCustomerName(), "/", o.getAssessCustomerName());
                assesRepaymentScoreDetailDto.setCustomerName(customerName);
                if (!SpringUtils.comparStr(o.getBusCustomerName(), o.getAssessCustomerName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("customerName");
                    validFieldDtos.setLabel("客户");
                    validFieldDtos.setSort(6);
                    validField.add(validFieldDtos);
                }
                String provinceName = StringUtils.join(o.getBusProvinceName(), "/", o.getAssessProvinceName());
                assesRepaymentScoreDetailDto.setProvinceName(provinceName);
                if (!SpringUtils.comparStr(o.getBusProvinceName(), o.getAssessProvinceName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("provinceName");
                    validFieldDtos.setLabel("省份");
                    validFieldDtos.setSort(7);
                    validField.add(validFieldDtos);
                }
                String accountAge = StringUtils.join(o.getBusAccountAge(), "/", o.getAssessAccountAge());
                assesRepaymentScoreDetailDto.setAccountAge(accountAge);
                if (!SpringUtils.comparStr(o.getBusAccountAge(), o.getAssessAccountAge())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("accountAge");
                    validFieldDtos.setLabel("账龄段");
                    validFieldDtos.setSort(8);
                    validField.add(validFieldDtos);
                }
                String internalAssessType = StringUtils.join(o.getBusInternalAssessType(), "/", o.getAssessInternalAssessType());
                assesRepaymentScoreDetailDto.setInternalAssessType(internalAssessType);
                if (!SpringUtils.comparStr(o.getBusRepayRemark(), o.getAssessRepayRemark())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("internalAssessType");
                    validFieldDtos.setLabel("内部考核类型");
                    validFieldDtos.setSort(9);
                    validField.add(validFieldDtos);
                }
                String serviceName = StringUtils.join(o.getBusServiceName(), "/", o.getAssessServiceName());
                assesRepaymentScoreDetailDto.setServiceName(serviceName);
                if (!SpringUtils.comparStr(o.getBusServiceName(), o.getAssessServiceName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("serviceName");
                    validFieldDtos.setLabel("服务类型");
                    validFieldDtos.setSort(10);
                    validField.add(validFieldDtos);
                }
                String productType = StringUtils.join(o.getBusProductType(), "/", o.getAssessProductType());
                assesRepaymentScoreDetailDto.setProductType(productType);
                if (!SpringUtils.comparStr(o.getBusProductType(), o.getAssessProductType())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("productType");
                    validFieldDtos.setLabel("产品类型");
                    validFieldDtos.setSort(11);
                    validField.add(validFieldDtos);
                }
                String busEntrustDate = o.getBusEntrustDate() == null ? "" : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, o.getBusEntrustDate());
                String asseessEntrustDate = o.getAssessEntrustDate() == null ? "" : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, o.getAssessEntrustDate());
                String entrustDate = StringUtils.join(busEntrustDate, "/", asseessEntrustDate);
                assesRepaymentScoreDetailDto.setEntrustDate(entrustDate);
                if (!busEntrustDate.equals(asseessEntrustDate)) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("entrustDate");
                    validFieldDtos.setLabel("委托日期");
                    validFieldDtos.setSort(12);
                    validField.add(validFieldDtos);
                }


                assesRepaymentScoreDetailDtos.add(assesRepaymentScoreDetailDto);
            });
            assesRepaymentDiffScoreDto.setValidField(validField);
            assesRepaymentDiffScoreDto.setRepaymentScoreDetails(assesRepaymentScoreDetailDtos);
        }
        return assesRepaymentDiffScoreDto;
    }

    @Override
    public ResponseInfo repaymentDiffScoreDetail(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId) {
        AssesRepaymentDiffScoreDto repaymentDiffScoreDto = getRepaymentDiff(year, month, businessId, orgRoleId, userId, groupId);
        return new ResponseInfo(true, repaymentDiffScoreDto);
    }

    /**
     * 获取调整差异明细
     *
     * @param year
     * @param month
     * @param businessId
     * @param orgRoleId
     * @param userId
     * @param groupId
     * @return
     */
    private AssesRepaymentDiffScoreDto getAdjustDiff(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId) {
        AssesRepaymentDiffScoreDto assesRepaymentDiffScoreDto = new AssesRepaymentDiffScoreDto();
        List<BAssessAdjustDiffData> list = new ArrayList<>();
        if (orgRoleId == 1) {
            list = bAssessAdjustDiffDataMapper.getDiffDataByDateAndUser(Integer.valueOf(year), Integer.valueOf(month), businessId, userId);
        }
        if (orgRoleId == 2) {
            // 获取考核人员配置  返回主管对应组id 主管
            String requestSupervisorResult = getAssessMemberConf(Integer.valueOf(year), Integer.valueOf(month), businessId, "44");
            // 获取考核人员配置  返回主管对应组id
            List<String> SupervisorGoupIds = getAssessGroupIds(requestSupervisorResult, userId);
            list = bAssessAdjustDiffDataMapper.getDiffDataByDateAndGroup(Integer.valueOf(year), Integer.valueOf(month), businessId, SupervisorGoupIds);
        }
        if (orgRoleId == 3) {
            // 获取考核人员配置  返回对应组id  经理
            String requestManageResult = getAssessMemberConf(Integer.valueOf(year), Integer.valueOf(month), businessId, "43");
            // 获取考核人员配置  返回经理对应组id
            List<String> manageGroupIds = getAssessGroupIds(requestManageResult, userId);
            list = bAssessAdjustDiffDataMapper.getDiffDataByDateAndGroup(Integer.valueOf(year), Integer.valueOf(month), businessId, manageGroupIds);
        }
        HashSet<ValidFieldDto> validField = new LinkedHashSet<>();
        ValidFieldDto validFieldDto = new ValidFieldDto();
        validFieldDto.setProps("id");
        validFieldDto.setLabel("调整id");
        validFieldDto.setSort(1);
        validField.add(validFieldDto);
        if (list.size() > 0) {
            List<AssesRepaymentScoreDetailDto> assesRepaymentScoreDetailDtos = new ArrayList<>();
            list.forEach(o -> {
                AssesRepaymentScoreDetailDto assesRepaymentScoreDetailDto = new AssesRepaymentScoreDetailDto();
                assesRepaymentScoreDetailDto.setId(String.valueOf(o.getAdjustId()));
                BigDecimal busSumAdjustScore = o.getBusSumAdjustScore() == null ? BigDecimal.ZERO : o.getBusSumAdjustScore();
                BigDecimal assessSumAdjustScore = o.getAssessSumAdjustScore() == null ? BigDecimal.ZERO : o.getAssessSumAdjustScore();
                if (!FormulaUtils.isEqu(busSumAdjustScore, assessSumAdjustScore)) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("adjustScore");
                    validFieldDtos.setLabel("调整分值");
                    validFieldDtos.setSort(6);
                    validField.add(validFieldDtos);
                }
                BigDecimal busSumObversionAdjustScore = o.getBusSumAdjustObversionScore() == null ? BigDecimal.ZERO : o.getBusSumAdjustObversionScore();
                BigDecimal assessSumObversionAdjustScore = o.getAssessSumAdjustObversionScore() == null ? BigDecimal.ZERO : o.getAssessSumAdjustObversionScore();
                if (!FormulaUtils.isEqu(busSumObversionAdjustScore, assessSumObversionAdjustScore)) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("obversionAdjustScore");
                    validFieldDtos.setLabel("调整分值");
                    validFieldDtos.setSort(7);
                    validField.add(validFieldDtos);
                    String obversionAdjustScore = StringUtils.join(FormulaUtils.round(busSumObversionAdjustScore, 2),
                            "/", FormulaUtils.round(assessSumObversionAdjustScore, 2));
                    assesRepaymentScoreDetailDto.setObversionAdjustScore(obversionAdjustScore);
                }
                String adjustScore = StringUtils.join(FormulaUtils.round(busSumAdjustScore, 2),
                        "/", FormulaUtils.round(assessSumAdjustScore, 2));
                assesRepaymentScoreDetailDto.setAdjustScore(adjustScore);
                if (!SpringUtils.comparStr(o.getBusUnitName(), o.getAssessUnitName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("unitName");
                    validFieldDtos.setLabel("经营单位");
                    validFieldDtos.setSort(2);
                    validField.add(validFieldDtos);
                }
                String unitName = StringUtils.join(o.getBusUnitName(), "/", o.getAssessUnitName());
                assesRepaymentScoreDetailDto.setUnitName(unitName);
                if (!SpringUtils.comparStr(o.getBusGroupName(), o.getAssessGroupName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("groupName");
                    validFieldDtos.setLabel("组别");
                    validFieldDtos.setSort(3);
                    validField.add(validFieldDtos);
                }
                String groupName = StringUtils.join(o.getBusGroupName(), "/", o.getAssessGroupName());
                assesRepaymentScoreDetailDto.setGroupName(groupName);
                if (!SpringUtils.comparStr(o.getBusUserName(), o.getAssessUserName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("userName");
                    validFieldDtos.setLabel("信控员");
                    validFieldDtos.setSort(4);
                    validField.add(validFieldDtos);
                }
                String userName = StringUtils.join(o.getBusUserName(), "/", o.getAssessUserName());
                assesRepaymentScoreDetailDto.setUserName(userName);
                if (!SpringUtils.comparStr(o.getBusRepayRemark(), o.getAssessRepayRemark())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("repayRemark");
                    validFieldDtos.setLabel("还款说明");
                    validFieldDtos.setSort(5);
                    validField.add(validFieldDtos);
                }
                String repayRemark = StringUtils.join(o.getBusRepayRemark(), "/", o.getAssessRepayRemark());
                assesRepaymentScoreDetailDto.setRepayRemark(repayRemark);

                String customerName = StringUtils.join(o.getBusCustomerName(), "/", o.getAssessCustomerName());
                assesRepaymentScoreDetailDto.setCustomerName(customerName);
                if (!SpringUtils.comparStr(o.getBusCustomerName(), o.getAssessCustomerName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("customerName");
                    validFieldDtos.setLabel("客户");
                    validFieldDtos.setSort(6);
                    validField.add(validFieldDtos);
                }
                String provinceName = StringUtils.join(o.getBusProvinceName(), "/", o.getAssessProvinceName());
                assesRepaymentScoreDetailDto.setProvinceName(provinceName);
                if (!SpringUtils.comparStr(o.getBusProvinceName(), o.getAssessProvinceName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("provinceName");
                    validFieldDtos.setLabel("省份");
                    validFieldDtos.setSort(7);
                    validField.add(validFieldDtos);
                }
                String accountAge = StringUtils.join(o.getBusAccountAge(), "/", o.getAssessAccountAge());
                assesRepaymentScoreDetailDto.setAccountAge(accountAge);
                if (!SpringUtils.comparStr(o.getBusAccountAge(), o.getAssessAccountAge())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("accountAge");
                    validFieldDtos.setLabel("账龄段");
                    validFieldDtos.setSort(8);
                    validField.add(validFieldDtos);
                }
                String internalAssessType = StringUtils.join(o.getBusInternalAssessType(), "/", o.getAssessInternalAssessType());
                assesRepaymentScoreDetailDto.setInternalAssessType(internalAssessType);
                if (!SpringUtils.comparStr(o.getBusRepayRemark(), o.getAssessRepayRemark())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("internalAssessType");
                    validFieldDtos.setLabel("内部考核类型");
                    validFieldDtos.setSort(9);
                    validField.add(validFieldDtos);
                }
                String serviceName = StringUtils.join(o.getBusServiceName(), "/", o.getAssessServiceName());
                assesRepaymentScoreDetailDto.setServiceName(serviceName);
                if (!SpringUtils.comparStr(o.getBusServiceName(), o.getAssessServiceName())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("serviceName");
                    validFieldDtos.setLabel("服务类型");
                    validFieldDtos.setSort(10);
                    validField.add(validFieldDtos);
                }
                String productType = StringUtils.join(o.getBusProductType(), "/", o.getAssessProductType());
                assesRepaymentScoreDetailDto.setProductType(productType);
                if (!SpringUtils.comparStr(o.getBusProductType(), o.getAssessProductType())) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("productType");
                    validFieldDtos.setLabel("产品类型");
                    validFieldDtos.setSort(11);
                    validField.add(validFieldDtos);
                }
                String busEntrustDate = o.getBusEntrustDate() == null ? "" : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, o.getBusEntrustDate());
                String asseessEntrustDate = o.getAssessEntrustDate() == null ? "" : DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, o.getAssessEntrustDate());
                String entrustDate = StringUtils.join(busEntrustDate, "/", asseessEntrustDate);
                assesRepaymentScoreDetailDto.setEntrustDate(entrustDate);
                if (!busEntrustDate.equals(asseessEntrustDate)) {
                    ValidFieldDto validFieldDtos = new ValidFieldDto();
                    validFieldDtos.setProps("entrustDate");
                    validFieldDtos.setLabel("委托日期");
                    validFieldDtos.setSort(12);
                    validField.add(validFieldDtos);
                }
                assesRepaymentScoreDetailDtos.add(assesRepaymentScoreDetailDto);
            });
            assesRepaymentDiffScoreDto.setValidField(validField);
            assesRepaymentDiffScoreDto.setRepaymentScoreDetails(assesRepaymentScoreDetailDtos);
        }
        return assesRepaymentDiffScoreDto;
    }

    @Override
    public ResponseInfo repaymentAdjustDiffScoreDetail(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId) {
        AssesRepaymentDiffScoreDto assesRepaymentDiffScoreDto = getAdjustDiff(year, month, businessId, orgRoleId, userId, groupId);
        return new ResponseInfo(true, assesRepaymentDiffScoreDto);
    }

    private List<String> getHeadArray(Set<ValidFieldDto> validFieldDtos) {
        if (validFieldDtos.size() == 0) {
            return null;
        }
        List<String> heads = new ArrayList<>();
        validFieldDtos.forEach(o -> {
            heads.add(o.getLabel());
        });
        return heads;
    }

    private List<String> getCodeArray(Set<ValidFieldDto> validFieldDtos) {
        if (validFieldDtos.size() == 0) {
            return null;
        }
        List<String> heads = new ArrayList<>();
        validFieldDtos.forEach(o -> {
            heads.add(o.getProps());
        });
        return heads;
    }

    @Override
    public ResponseInfo repaymentDiffExport(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId) {
        AssesRepaymentDiffScoreDto assesRepaymentDiffScoreDto = getRepaymentDiff(year, month, businessId, orgRoleId, userId, groupId);
        if (assesRepaymentDiffScoreDto.getValidField() == null) {
            return new ResponseInfo(true, "暂无导出数据");
        }
        List<String> columnNames = getHeadArray(assesRepaymentDiffScoreDto.getValidField());
        List<String> columnCodes = getCodeArray(assesRepaymentDiffScoreDto.getValidField());
        // 导出Excel
        String fileName = DateUtils.dateTimeNow() + "_还款差异明细";
        String filePath = fileUploadService.saveExcel(fileName, columnNames, columnCodes, assesRepaymentDiffScoreDto.getRepaymentScoreDetails(), 1L);
        return new ResponseInfo(true, filePath);
    }

    @Override
    public ResponseInfo repaymentAdjustDiffExport(String year, String month, String businessId, Integer orgRoleId, Long userId, Long groupId) {
        AssesRepaymentDiffScoreDto assesRepaymentDiffScoreDto = getAdjustDiff(year, month, businessId, orgRoleId, userId, groupId);
        if (assesRepaymentDiffScoreDto.getValidField() == null) {
            return new ResponseInfo(true, "暂无导出数据");
        }
        List<String> columnNames = getHeadArray(assesRepaymentDiffScoreDto.getValidField());
        List<String> columnCodes = getCodeArray(assesRepaymentDiffScoreDto.getValidField());
        // 导出Excel
        String fileName = DateUtils.dateTimeNow() + "_还款调整差异明细";
        String filePath = fileUploadService.saveExcel(fileName, columnNames, columnCodes, assesRepaymentDiffScoreDto.getRepaymentScoreDetails(), 1L);
        return new ResponseInfo(true, filePath);
    }

    @Override
    public void test() {
        System.out.println("hhhhhhhh  调用了第一次封账的存款条目数");
    }

    /**
     * 批量插入花名册信息
     *
     * @param businessId
     * @param year
     * @param month
     * @param startTime
     * @param endTime
     */
    private void batchInsertSealUserList(Integer businessId, Integer year, Integer month, String startTime, String endTime) {
        //考核在册人员
        List<AssessSealUser> assessCollectorUserList = assessSealUserMapper1.getAssessUserList(year, month, businessId, startTime, endTime, 47);// 信控员
        List<BAssessDataCollectorSum> bAssessDataCollectorSumList = Lists.newArrayList();
        assessCollectorUserList.forEach(o -> {
            //统计每个信控员的汇总信息
            BAssessDataCollectorSum bAssessDataCollectorSum = bAssessDataCollectorSumMapper.selectByAssessDateAndBusinessIdAndUserId(year, month, String.valueOf(businessId), o.getUserId());
            if (bAssessDataCollectorSum == null) {
                bAssessDataCollectorSum = new BAssessDataCollectorSum();
                bAssessDataCollectorSum.setId(UUIDUtil.getUUID());
                bAssessDataCollectorSum.setAssessYear(String.valueOf(o.getAssessYear()));
                bAssessDataCollectorSum.setAssessMonth(String.valueOf(o.getAssessMonth()));
                bAssessDataCollectorSum.setBusinessId(businessId);
                bAssessDataCollectorSum.setUserId(o.getUserId());
                bAssessDataCollectorSum.setUserCode(o.getUserCode());
                bAssessDataCollectorSum.setUserName(o.getUserName());
                bAssessDataCollectorSum.setUnitId(o.getUnitId());
                bAssessDataCollectorSum.setUnitName(o.getUnitName());
                bAssessDataCollectorSum.setGroupId(o.getGroupId());
                bAssessDataCollectorSum.setGroupName(o.getGroupName());
                bAssessDataCollectorSum.setCreateTime(DateUtils.now());
                bAssessDataCollectorSumList.add(bAssessDataCollectorSum);
            }
        });
        if (bAssessDataCollectorSumList.size() > 0) {
            bAssessDataCollectorSumMapper.batchInsert(bAssessDataCollectorSumList);
        }
        List<AssessSealUser> assessSupervisorUserList = assessSealUserMapper1.getAssessUserList(year, month, businessId, startTime, endTime, 44);// 信控主管
        List<BAssessDataSupervisorSum> bAssessDataSupervisorSumList = Lists.newArrayList();
        assessSupervisorUserList.forEach(o -> {
            BAssessDataSupervisorSum bAssessDataSupervisorSum = bAssessDataSupervisorSumMapper.selectByAssessDateAndBusinessIdAndUserId(year, month, String.valueOf(businessId), o.getUserId());
            if (bAssessDataSupervisorSum == null) {
                bAssessDataSupervisorSum = new BAssessDataSupervisorSum();
                bAssessDataSupervisorSum.setId(UUIDUtil.getUUID());
                bAssessDataSupervisorSum.setAssessYear(String.valueOf(o.getAssessYear()));
                bAssessDataSupervisorSum.setAssessMonth(String.valueOf(o.getAssessMonth()));
                bAssessDataSupervisorSum.setBusinessId(businessId);
                bAssessDataSupervisorSum.setUserId(o.getUserId());
                bAssessDataSupervisorSum.setUserCode(o.getUserCode());
                bAssessDataSupervisorSum.setUserName(o.getUserName());
                bAssessDataSupervisorSum.setUnitId(o.getUnitId());
                bAssessDataSupervisorSum.setUnitName(o.getUnitName());
                bAssessDataSupervisorSum.setGroupId(o.getGroupId());
                bAssessDataSupervisorSum.setGroupName(o.getGroupName());
                bAssessDataSupervisorSum.setCreateTime(DateUtils.now());
                bAssessDataSupervisorSumList.add(bAssessDataSupervisorSum);
            }
        });
        if (bAssessDataSupervisorSumList.size() > 0) {
            bAssessDataSupervisorSumMapper.batchInsert(bAssessDataSupervisorSumList);
        }
        List<AssessSealUser> assessManagerUserList = assessSealUserMapper1.getAssessUserList(year, month, businessId, startTime, endTime, 43);// 信控经理
        List<BAssessDataManagerSum> bAssessDataManagerSumList = Lists.newArrayList();
        assessManagerUserList.forEach(o -> {
            BAssessDataManagerSum bAssessDataManagerSum = bAssessDataManagerSumMapper.selectByAssessDateAndBusinessIdAndUserId(year, month, String.valueOf(businessId), o.getUserId());
            if (bAssessDataManagerSum == null) {
                bAssessDataManagerSum = new BAssessDataManagerSum();
                bAssessDataManagerSum.setId(UUIDUtil.getUUID());
                bAssessDataManagerSum.setAssessYear(String.valueOf(o.getAssessYear()));
                bAssessDataManagerSum.setAssessMonth(String.valueOf(o.getAssessMonth()));
                bAssessDataManagerSum.setBusinessId(businessId);
                bAssessDataManagerSum.setUserId(o.getUserId());
                bAssessDataManagerSum.setUserCode(o.getUserCode());
                bAssessDataManagerSum.setUserName(o.getUserName());
                bAssessDataManagerSum.setUnitId(o.getUnitId());
                bAssessDataManagerSum.setUnitName(o.getUnitName());
                bAssessDataManagerSum.setGroupId(o.getGroupId());
                bAssessDataManagerSum.setGroupName(o.getGroupName());
                bAssessDataManagerSum.setCreateTime(DateUtils.now());
                bAssessDataManagerSumList.add(bAssessDataManagerSum);
            }
        });
        if (bAssessDataManagerSumList.size() > 0) {
            bAssessDataManagerSumMapper.batchInsert(bAssessDataManagerSumList);
        }
    }

}
