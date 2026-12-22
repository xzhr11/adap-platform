package com.adap.service;

import com.adap.common.BizException;
import com.adap.common.LoginUser;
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

    public PageResult<Device> page(String keyword, String type, Integer status,
                                   int page, int size, LoginUser user) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        int offset = (Math.max(page, 1) - 1) * safeSize;
        // 模糊查询的关键字在 Java 侧拼好，避免各数据库 CONCAT 写法差异
        String like = (keyword == null || keyword.trim().isEmpty()) ? null : "%" + keyword.trim() + "%";
        // 操作员只看归属自己的设备
        Long onlyUserId = user.isAdmin() ? null : user.getId();
        long total = deviceMapper.count(like, type, status, onlyUserId);
        return PageResult.of(total, total == 0 ? java.util.Collections.emptyList()
                : deviceMapper.page(like, type, status, onlyUserId, offset, safeSize));
    }

    public void save(DeviceForm form, LoginUser user) {
        if (deviceMapper.countByNo(form.getDeviceNo().trim(), form.getId()) > 0) {
            throw new BizException("设备编号已存在：" + form.getDeviceNo());
        }
        // 归属人：管理员可指定给他人，操作员固定为自己；编辑时操作员不能改动已有归属
        Long ownerId = user.isAdmin()
                ? (form.getOwnerId() == null ? user.getId() : form.getOwnerId())
                : user.getId();
        if (form.getId() != null && !user.isAdmin()) {
            Device exist = deviceMapper.findById(form.getId());
            if (exist == null) {
                throw new BizException(404, "设备不存在或已被删除");
            }
            if (exist.getUserId() != null && !exist.getUserId().equals(user.getId())) {
                throw new BizException(403, "只能维护自己名下的设备");
            }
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
        device.setUserId(ownerId);

        if (form.getId() == null) {
            deviceMapper.insert(device);
        } else if (deviceMapper.update(device) == 0) {
            throw new BizException(404, "设备不存在或已被删除");
        }
    }

    public void delete(Long id, LoginUser user) {
        Device exist = deviceMapper.findById(id);
        if (exist == null) {
            throw new BizException(404, "设备不存在或已被删除");
        }
        if (!user.isAdmin() && (exist.getUserId() == null || !exist.getUserId().equals(user.getId()))) {
            throw new BizException(403, "只能删除自己名下的设备");
        }
        deviceMapper.delete(id);
    }
}
