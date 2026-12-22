package com.adap.mapper;

import com.adap.dto.StatItem;
import com.adap.entity.DetectionObject;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 检测目标明细 Mapper
 */
public interface DetectionObjectMapper {

    int batchInsert(@Param("list") List<DetectionObject> list);

    List<DetectionObject> listByTask(@Param("taskId") Long taskId);

    /** 按类别统计（可按起始时间过滤） */
    List<StatItem> labelDistribution(@Param("startDate") String startDate,
                                     @Param("userId") Long userId);
}
