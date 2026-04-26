package com.cbf.schedule;

import com.cbf.assess.dto.AssessTaskSchedule;
import com.cbf.assess.mapper.TaskScheduleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;

public class DynamicTaskConfig implements SchedulingConfigurer {
    @Autowired
    private TaskScheduleMapper taskScheduleMapper;

    @Override
    public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
        taskRegistrar.addTriggerTask(
                // 添加任务内容
                () -> System.out.println("执行动态定时任务：" + LocalDateTime.now()),
                // 设置触发器
                triggerContext -> {
                    // 从数据库获取任务时间
                    List<AssessTaskSchedule> taskList = taskScheduleMapper.selectList(null);
                    for (AssessTaskSchedule task : taskList) {
                        LocalDateTime taskTime = task.getTaskTime();
                        if (taskTime.isAfter(LocalDateTime.now())) {
                            // 如果任务时间在当前时间之后，则返回任务时间
                            return new Date(taskTime.toInstant(ZoneOffset.UTC).toEpochMilli());
                        }
                    }
                    // 如果没有符合条件的任务，返回null
                    return null;
                }
        );
    }
}
