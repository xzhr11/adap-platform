package com.adap.service;

import com.adap.common.PageResult;
import com.adap.dto.VehicleForm;
import com.adap.entity.Vehicle;

import java.util.List;

public interface VehicleService {

    PageResult<Vehicle> page(String keyword, Integer status, int page, int size);

    List<Vehicle> listAll();

    void save(VehicleForm form);

    void delete(Long id);
}
