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

    PageResult<DetectionTask> page(TaskQuery query, LoginUser user);

    TaskDetailVO detail(Long taskId, LoginUser user);

    /** 检测服务健康状态 */
    Map<String, Object> serviceHealth();
}
