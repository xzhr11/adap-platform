package com.adap.mapper;

import com.adap.dto.StatItem;
import com.adap.dto.WarningQuery;
import com.adap.entity.WarningRecord;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预警记录 Mapper
 */
public interface WarningMapper {

    int batchInsert(@Param("list") List<WarningRecord> list);

    List<WarningRecord> page(@Param("q") WarningQuery query);

    long count(@Param("q") WarningQuery query);

    WarningRecord findById(@Param("id") Long id);

    List<WarningRecord> listByTask(@Param("taskId") Long taskId);

    int handle(@Param("id") Long id,
               @Param("remark") String remark,
               @Param("handleTime") LocalDateTime handleTime);

    int updateSuggestion(@Param("id") Long id,
                         @Param("suggestion") String suggestion,
                         @Param("time") LocalDateTime time);

    long countToday(@Param("userId") Long userId);

    long countUnhandled(@Param("userId") Long userId);

    List<StatItem> levelDistribution(@Param("startDate") String startDate,
                                     @Param("userId") Long userId);

    List<StatItem> typeDistribution(@Param("startDate") String startDate,
                                    @Param("userId") Long userId);

    /** 供 Service 层按日期分组统计（避免依赖数据库日期函数，兼容 MySQL / H2） */
    List<WarningRecord> listSince(@Param("startDate") String startDate,
                                  @Param("userId") Long userId);
}
