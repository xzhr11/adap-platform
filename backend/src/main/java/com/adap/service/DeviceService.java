package com.adap.service;

import com.adap.common.BizException;
import com.adap.common.PageResult;
import com.adap.dto.DeviceForm;
import com.adap.entity.Device;
import com.adap.mapper.DeviceMapper;
import org.springframework.stereotype.Service;

/**
 * 车载设备管理
 */
@Service
public class DeviceService {

    private static final int MAX_PAGE_SIZE = 100;

    private final DeviceMapper deviceMapper;

    public DeviceService(DeviceMapper deviceMapper) {
        this.deviceMapper = deviceMapper;
    }

    public PageResult<Device> page(String keyword, String type, Integer status, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int offset = (Math.max(page, 1) - 1) * safeSize;
        // 模糊查询的关键字在 Java 侧拼好，避免各数据库 CONCAT 写法差异
        String like = (keyword == null || keyword.trim().isEmpty()) ? null : "%" + keyword.trim() + "%";
        long total = deviceMapper.count(like, type, status);
        return PageResult.of(total, total == 0 ? java.util.Collections.emptyList()
                : deviceMapper.page(like, type, status, offset, safeSize));
    }

    public void save(DeviceForm form) {
        if (deviceMapper.countByNo(form.getDeviceNo().trim(), form.getId()) > 0) {
            throw new BizException("设备编号已存在：" + form.getDeviceNo());
        }
        Device device = new Device();
        device.setId(form.getId());
        device.setDeviceNo(form.getDeviceNo().trim());
        device.setName(form.getName().trim());
        device.setType(form.getType());
        device.setVehicleId(form.getVehicleId());
        device.setStatus(form.getStatus() == null ? 1 : form.getStatus());
        device.setInstallDate(form.getInstallDate());
        device.setRemark(form.getRemark());

        if (form.getId() == null) {
            deviceMapper.insert(device);
        } else if (deviceMapper.update(device) == 0) {
            throw new BizException(404, "设备不存在或已被删除");
        }
    }

    public void delete(Long id) {
        if (deviceMapper.findById(id) == null) {
            throw new BizException(404, "设备不存在或已被删除");
        }
        deviceMapper.delete(id);
    }
}
