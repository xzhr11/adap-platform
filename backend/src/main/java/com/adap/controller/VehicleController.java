package com.adap.controller;

import com.adap.common.BizException;
import com.adap.common.PageResult;
import com.adap.common.Result;
import com.adap.common.UserContext;
import com.adap.dto.VehicleForm;
import com.adap.entity.Vehicle;
import com.adap.service.VehicleService;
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
import java.util.List;

/**
 * 车辆档案管理
 */
@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping
    public Result<PageResult<Vehicle>> page(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) Integer status,
                                            @RequestParam(defaultValue = "1") int page,
                                            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(vehicleService.page(keyword, status, page, size));
    }

    @GetMapping("/all")
    public Result<List<Vehicle>> all() {
        return Result.ok(vehicleService.listAll());
    }

    @PostMapping
    public Result<Void> create(@Valid @RequestBody VehicleForm form) {
        form.setId(null);
        vehicleService.save(form);
        return Result.ok();
    }

    @PutMapping
    public Result<Void> update(@Valid @RequestBody VehicleForm form) {
        if (form.getId() == null) {
            throw new BizException("缺少车辆编号");
        }
        vehicleService.save(form);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        if (!UserContext.require().isAdmin()) {
            throw new BizException(403, "仅管理员可删除车辆档案");
        }
        vehicleService.delete(id);
        return Result.ok();
    }
}
