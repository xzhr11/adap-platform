package com.adap.mapper;

import com.adap.entity.Device;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 车载设备 Mapper
 */
public interface DeviceMapper {

    List<Device> page(@Param("keyword") String keyword,
                      @Param("type") String type,
                      @Param("status") Integer status,
                      @Param("onlyUserId") Long onlyUserId,
                      @Param("offset") int offset,
                      @Param("size") int size);

    long count(@Param("keyword") String keyword,
               @Param("type") String type,
               @Param("status") Integer status,
               @Param("onlyUserId") Long onlyUserId);

    Device findById(@Param("id") Long id);

    int countByNo(@Param("deviceNo") String deviceNo, @Param("excludeId") Long excludeId);

    int insert(Device device);

    int update(Device device);

    int delete(@Param("id") Long id);
}
