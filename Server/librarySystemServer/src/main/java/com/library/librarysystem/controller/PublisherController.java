package com.library.librarysystem.controller;

import com.library.librarysystem.common.Result;
import com.library.librarysystem.common.annotation.OperationLog;
import com.library.librarysystem.entity.Publisher;
import com.library.librarysystem.mapper.PublisherMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/publishers")
@RequiredArgsConstructor
public class PublisherController {
    private final PublisherMapper publisherMapper;

    @GetMapping
    public Result<List<Publisher>> list() {
        return Result.success(publisherMapper.selectList(null));
    }

    @GetMapping("/page")
    @PreAuthorize("hasAuthority('publisher:list')")
    public Result<List<Publisher>> page(@RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "20") int size) {
        return Result.success(publisherMapper.selectList(null));
    }

    @OperationLog(module = "publisher", operation = "新增出版社")
    @PostMapping
    @PreAuthorize("hasAuthority('publisher:create')")
    public Result<Void> create(@RequestBody Publisher publisher) {
        publisherMapper.insert(publisher);
        return Result.success();
    }

    @OperationLog(module = "publisher", operation = "编辑出版社")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('publisher:edit')")
    public Result<Void> update(@PathVariable Long id, @RequestBody Publisher publisher) {
        publisher.setId(id);
        publisherMapper.updateById(publisher);
        return Result.success();
    }

    @OperationLog(module = "publisher", operation = "删除出版社")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('publisher:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        publisherMapper.deleteById(id);
        return Result.success();
    }
}
