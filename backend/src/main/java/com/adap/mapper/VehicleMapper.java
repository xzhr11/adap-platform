package com.adap.mapper;

import com.adap.entity.Vehicle;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 车辆档案 Mapper
 */
public interface VehicleMapper {

    List<Vehicle> page(@Param("keyword") String keyword,
                       @Param("status") Integer status,
                       @Param("offset") int offset,
                       @Param("size") int size);

    long count(@Param("keyword") String keyword, @Param("status") Integer status);

    List<Vehicle> listAll();

    Vehicle findById(@Param("id") Long id);

    int insert(Vehicle vehicle);

    int update(Vehicle vehicle);

    int delete(@Param("id") Long id);

    int countByPlate(@Param("plateNo") String plateNo, @Param("excludeId") Long excludeId);
}
