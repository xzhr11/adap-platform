package com.adap.dto;

import com.adap.entity.DetectionObject;
import com.adap.entity.DetectionTask;
import com.adap.entity.WarningRecord;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务详情：任务信息 + 目标明细 + 关联预警
 */
@Data
public class TaskDetailVO {

    private DetectionTask task;
    private List<DetectionObject> objects = new ArrayList<>();
    private List<WarningRecord> warnings = new ArrayList<>();
}
