package com.adap.controller;

import com.adap.common.PageResult;
import com.adap.common.Result;
import com.adap.common.UserContext;
import com.adap.dto.TaskDetailVO;
import com.adap.dto.TaskQuery;
import com.adap.entity.DetectionTask;
import com.adap.service.DetectionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 检测中心：上传图片 → 调用 YOLO → 返回目标与预警
 */
@RestController
@RequestMapping("/api/detection")
public class DetectionController {

    private final DetectionService detectionService;

    public DetectionController(DetectionService detectionService) {
        this.detectionService = detectionService;
    }

    @PostMapping("/upload")
    public Result<TaskDetailVO> upload(@RequestParam("file") MultipartFile file,
                                       @RequestParam(required = false) Long vehicleId,
                                       @RequestParam(required = false) Double ownSpeed) {
        return Result.ok(detectionService.detect(file, vehicleId, ownSpeed));
    }

    @PostMapping("/video")
    public Result<TaskDetailVO> video(@RequestParam("file") MultipartFile file,
                                      @RequestParam(required = false) Long vehicleId,
                                      @RequestParam(required = false) Double ownSpeed,
                                      @RequestParam(required = false) Integer frames,
                                      @RequestParam(required = false) Double interval) {
        return Result.ok(detectionService.detectVideo(file, vehicleId, ownSpeed, frames, interval));
    }

    @GetMapping("/tasks")
    public Result<PageResult<DetectionTask>> tasks(TaskQuery query) {
        return Result.ok(detectionService.page(query, UserContext.require()));
    }

    @GetMapping("/tasks/{id}")
    public Result<TaskDetailVO> detail(@PathVariable Long id) {
        return Result.ok(detectionService.detail(id, UserContext.require()));
    }

    @GetMapping("/health")
    public Result<Map<String, Object>> health() {
        return Result.ok(detectionService.serviceHealth());
    }
}
