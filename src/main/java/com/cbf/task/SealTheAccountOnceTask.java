package com.cbf.task;

import com.cbf.assess.dto.RepaymentDateCompareForm;
import com.cbf.assess.mapper.CronMapper;
import com.cbf.assess.service.AssessVerificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 一次封账定时任务
 * @author hujl
 * 三个板块
 * assess/saveRepaymentTotal  考核库还款条目数
 * assess/saveUserCount   存储ioscar花名册数据
 * job定时
 */
@Component
@EnableScheduling
public class SealTheAccountOnceTask implements SchedulingConfigurer {

    @Autowired
    protected CronMapper cronMapper;
    @Autowired
    protected AssessVerificationService assessVerificationService;

    @Override
    public void configureTasks(ScheduledTaskRegistrar scheduledTaskRegistrar) {
        scheduledTaskRegistrar.addTriggerTask(() -> process(),
                triggerContext -> {
                    System.out.println("=======获取定时配置====");
                    String cron = cronMapper.getCron(4);
                    System.out.println("=======获取定时配置===="+cron);
                    if (cron == null) {
                        System.out.println("cron is null");
                    }else{
                        return Date.from(new CronTrigger(cron).nextExecutionTime(triggerContext).toInstant());
                    }
                    return null;
                });
    }
    //定时拉取所有的项目的对应的禅道的需求
    private void process() {
        RepaymentDateCompareForm form = new RepaymentDateCompareForm();
        form.setYear("2025");
        saveRepaymentTotalAndUserCount(form);
        assessVerificationService.execJob(form);
    }

    private void saveRepaymentTotalAndUserCount(RepaymentDateCompareForm form){
        List<String> businessIdList = new ArrayList<>();
        businessIdList.add("1");
        businessIdList.add("2");
      //  businessIdList.add("3");
        for (String businessid : businessIdList) {
            // 检查线程是否被中断，如果被中断则退出循环
            if (Thread.currentThread().isInterrupted()) {
                break;
            }
            form.setBusinessId(businessid);
            System.out.println("=======开始执行存储条目任务=======");
            assessVerificationService.saveRepaymentTotal(form.getYear(),form.getMonth(),form.getBusinessId());
            System.out.println("=======开始执行花名册任务=======");
            assessVerificationService.saveUserCount(form.getYear(),form.getMonth(),form.getBusinessId());
            try {
                System.out.println("=======开始睡眠60秒=======");
                Thread.sleep(6000);
            } catch (InterruptedException e) {
                // 重新设置中断状态
                Thread.currentThread().interrupt();
                // 记录日志
                System.err.println("线程休眠被中断: " + e.getMessage());
                // 可以选择在这里退出循环
                break;
            }
        };
    }


}
