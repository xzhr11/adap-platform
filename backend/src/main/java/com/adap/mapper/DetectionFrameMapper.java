package com.adap.mapper;

import com.adap.entity.DetectionFrame;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 视频抽帧结果 Mapper
 */
public interface DetectionFrameMapper {

    int batchInsert(@Param("list") List<DetectionFrame> list);

    List<DetectionFrame> listByTask(@Param("taskId") Long taskId);
}
