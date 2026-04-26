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
import java.util.Calendar;
import java.util.Date;
import java.util.List;


/**
 * 二次封账定时任务
 * @author hujl
 * 三个板块
 * assess/saveRepaymentScore  (存储ioscar及考核分值差异数据)
 * job定时
 */
@Component
@EnableScheduling
public class SealTheAccountTwiceTask implements SchedulingConfigurer {

    @Autowired
    protected CronMapper cronMapper;
    @Autowired
    protected AssessVerificationService assessVerificationService;


    public static void main(String[] args) {
            // 使用 Calendar 类
            Calendar calendar = Calendar.getInstance();
            calendar.add(Calendar.MONTH, -1);
            int lastMonth = calendar.get(Calendar.MONTH) + 1; // Calendar 月份从 0 开始，所以加 1
             System.out.println(String.format("%02d", lastMonth)); // 格式化为两位数字
    }

    @Override
    public void configureTasks(ScheduledTaskRegistrar scheduledTaskRegistrar) {
        scheduledTaskRegistrar.addTriggerTask(() -> process(),
                triggerContext -> {
                    String cron = cronMapper.getCron(5);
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
        saveRepaymentScore(form);
        assessVerificationService.execJob(form);
    }

    private void saveRepaymentScore(RepaymentDateCompareForm form){
        List<String> businessIdList = new ArrayList<>();
        businessIdList.add("1");
        businessIdList.add("2");
        businessIdList.add("3");
        for (String businessid : businessIdList) {
            // 检查线程是否被中断，如果被中断则退出循环
            if (Thread.currentThread().isInterrupted()) {
                break;
            }
            assessVerificationService.saveRepaymentScore(form.getYear(),form.getMonth(),businessid);
            try {
                System.out.println("=======开始睡眠60秒=======");
                Thread.sleep(30000);
            } catch (InterruptedException e) {
                // 重新设置中断状态
                Thread.currentThread().interrupt();
                // 记录日志
                System.err.println("线程休眠被中断: " + e.getMessage());
                // 可以选择在这里退出循环
                break;
            }
        }
    }



}
