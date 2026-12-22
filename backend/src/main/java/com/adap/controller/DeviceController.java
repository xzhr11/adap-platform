package com.adap.controller;

import com.adap.common.BizException;
import com.adap.common.PageResult;
import com.adap.common.Result;
import com.adap.common.UserContext;
import com.adap.dto.DeviceForm;
import com.adap.entity.Device;
import com.adap.service.DeviceService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 车载设备管理
 */
@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    public Result<PageResult<Device>> page(@RequestParam(required = false) String keyword,
                                           @RequestParam(required = false) String type,
                                           @RequestParam(required = false) Integer status,
                                           @RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return Result.ok(deviceService.page(keyword, type, status, page, size));
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody DeviceForm form) {
        form.setId(null);
        deviceService.save(form);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody DeviceForm form) {
        if (form.getId() == null) {
            throw new BizException("缺少设备编号");
        }
        deviceService.save(form);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!UserContext.require().isAdmin()) {
            throw new BizException(403, "仅管理员可删除设备");
        }
        deviceService.delete(id);
        return Result.ok();
    }
}
