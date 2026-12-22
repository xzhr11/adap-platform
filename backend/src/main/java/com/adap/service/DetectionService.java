package com.adap.service;

import com.adap.common.LoginUser;
import com.adap.common.PageResult;
import com.adap.dto.TaskDetailVO;
import com.adap.dto.TaskQuery;
import com.adap.entity.DetectionTask;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface DetectionService {

    /** 上传图片并执行一次完整检测流程 */
    TaskDetailVO detect(MultipartFile file, Long vehicleId, Double ownSpeedKmh);

    /**
     * 上传车载视频，按固定间隔抽帧后逐帧检测
     *
     * @param maxFrames   最多分析帧数（后端会再夹到 2-12）
     * @param intervalSec 抽帧间隔（秒）
     */
    TaskDetailVO detectVideo(MultipartFile file, Long vehicleId, Double ownSpeedKmh,
                             Integer maxFrames, Double intervalSec);

    PageResult<DetectionTask> page(TaskQuery query, LoginUser user);

    TaskDetailVO detail(Long taskId, LoginUser user);

    /** 检测服务健康状态 */
    Map<String, Object> serviceHealth();
}
