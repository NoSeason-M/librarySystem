package com.library.librarysystem.controller;

import com.library.librarysystem.common.Result;
import com.library.librarysystem.common.annotation.OperationLog;
import com.library.librarysystem.entity.Location;
import com.library.librarysystem.mapper.LocationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
@RequiredArgsConstructor
public class LocationController {
    private final LocationMapper locationMapper;

    @GetMapping
    public Result<List<Location>> list() {
        return Result.success(locationMapper.selectList(null));
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('location:list')")
    public Result<List<Location>> page(@RequestParam(defaultValue = "1") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return Result.success(locationMapper.selectList(null));
    }

    @OperationLog(module = "location", operation = "新增馆藏地")
    @PostMapping
    @PreAuthorize("hasAuthority('location:create')")
    public Result<Void> create(@RequestBody Location location) {
        locationMapper.insert(location);
        return Result.success();
    }

    @OperationLog(module = "location", operation = "编辑馆藏地")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('location:edit')")
    public Result<Void> update(@PathVariable Long id, @RequestBody Location location) {
        location.setId(id);
        locationMapper.updateById(location);
        return Result.success();
    }

    @OperationLog(module = "location", operation = "删除馆藏地")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('location:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        locationMapper.deleteById(id);
        return Result.success();
    }
}
