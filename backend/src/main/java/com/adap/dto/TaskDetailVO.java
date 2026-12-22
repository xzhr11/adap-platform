package com.adap.dto;

import com.adap.entity.DetectionFrame;
import com.adap.entity.DetectionObject;
import com.adap.entity.DetectionTask;
import com.adap.entity.WarningRecord;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务详情：任务信息 + 目标明细 + 关联预警 + 视频逐帧时间轴
 */
@Data
public class TaskDetailVO {

    private DetectionTask task;
    private List<DetectionObject> objects = new ArrayList<>();
    private List<WarningRecord> warnings = new ArrayList<>();
    /** 仅视频抽帧任务有值：每个抽样帧的目标数与最高风险，用于画风险时间轴 */
    private List<DetectionFrame> frames = new ArrayList<>();
}
