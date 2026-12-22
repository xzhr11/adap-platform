package com.adap.mapper;

import com.adap.dto.TaskQuery;
import com.adap.entity.DetectionTask;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 检测任务 Mapper
 */
public interface DetectionTaskMapper {

    int insert(DetectionTask task);

    int updateResult(DetectionTask task);

    int updateStatus(@Param("id") Long id, @Param("status") String status, @Param("errorMsg") String errorMsg);

    DetectionTask findById(@Param("id") Long id);

    List<DetectionTask> page(@Param("q") TaskQuery query);

    long count(@Param("q") TaskQuery query);

    List<DetectionTask> recent(@Param("limit") int limit, @Param("userId") Long userId);

    long countToday(@Param("userId") Long userId);

    long countAll(@Param("userId") Long userId);

    Double avgCost(@Param("userId") Long userId);

    /** 查询指定时间之后的轻量任务记录，供统计按天分组使用 */
    List<DetectionTask> listSince(@Param("startDate") String startDate,
                                  @Param("userId") Long userId);
}
