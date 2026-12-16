package com.adap.service.impl;

import com.adap.common.BizException;
import com.adap.common.PageResult;
import com.adap.dto.VehicleForm;
import com.adap.entity.Vehicle;
import com.adap.mapper.VehicleMapper;
import com.adap.service.VehicleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VehicleServiceImpl implements VehicleService {

    private final VehicleMapper vehicleMapper;

    public VehicleServiceImpl(VehicleMapper vehicleMapper) {
        this.vehicleMapper = vehicleMapper;
    }

    @Override
    public PageResult<Vehicle> page(String keyword, Integer status, int page, int size) {
        int p = Math.max(page, 1);
        int s = Math.min(Math.max(size, 1), 100);
        String kw = keyword == null || keyword.trim().isEmpty() ? null : "%" + keyword.trim() + "%";
        long total = vehicleMapper.count(kw, status);
        List<Vehicle> list = vehicleMapper.page(kw, status, (p - 1) * s, s);
        return PageResult.of(total, list);
    }

    @Override
    public List<Vehicle> listAll() {
        return vehicleMapper.listAll();
    }

    @Override
    @Transactional
    public void save(VehicleForm form) {
        int dup = vehicleMapper.countByPlate(form.getPlateNo().trim(), form.getId());
        if (dup > 0) {
            throw new BizException("车牌号已存在");
        }
        Vehicle vehicle = new Vehicle();
        vehicle.setId(form.getId());
        vehicle.setPlateNo(form.getPlateNo().trim());
        vehicle.setModel(form.getModel());
        vehicle.setDriverName(form.getDriverName());
        vehicle.setStatus(form.getStatus() == null ? 1 : form.getStatus());
        vehicle.setRemark(form.getRemark());
        if (form.getId() == null) {
            vehicleMapper.insert(vehicle);
        } else {
            if (vehicleMapper.findById(form.getId()) == null) {
                throw new BizException(404, "车辆不存在");
            }
            vehicleMapper.update(vehicle);
        }
    }

    @Override
    public void delete(Long id) {
        if (vehicleMapper.findById(id) == null) {
            throw new BizException(404, "车辆不存在");
        }
        vehicleMapper.delete(id);
    }
}
