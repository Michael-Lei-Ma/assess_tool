package com.cbf.assess.dto;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("assess_task_schedule")
public class AssessTaskSchedule {
    private Long id;
    private String taskName;
    private LocalDateTime taskTime;
}
