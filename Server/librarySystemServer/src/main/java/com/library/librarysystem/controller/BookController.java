package com.library.librarysystem.controller;

import com.library.librarysystem.common.Result;
import com.library.librarysystem.common.annotation.OperationLog;
import com.library.librarysystem.service.BookService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/books")
@RequiredArgsConstructor
public class BookController {
    private final BookService bookService;

    @GetMapping("/admin/list")
    @PreAuthorize("hasAuthority('book:list')")
    public Result<Map<String, Object>> adminList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String isbn,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String publisher,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String binding,
            @RequestParam(required = false) String yearStart,
            @RequestParam(required = false) String yearEnd,
            @RequestParam(required = false) String statusFilter,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(bookService.listAdminBooks(keyword, author, isbn, categoryId, publisher, language, binding, yearStart, yearEnd, statusFilter, page, size));
    }

    @OperationLog(module = "book", operation = "新增图书")
    @PostMapping @PreAuthorize("hasAuthority('book:create')")
    public Result<Map<String, Object>> create(@RequestBody Map<String, Object> req) {
        return Result.success(Map.of("bookId", bookService.createBook(req)));
    }
    @OperationLog(module = "book", operation = "编辑图书")
    @PutMapping("/{id}") @PreAuthorize("hasAuthority('book:edit')")
    public Result<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        bookService.updateBook(id, req); return Result.success();
    }
    @OperationLog(module = "book", operation = "删除图书")
    @DeleteMapping("/{id}") @PreAuthorize("hasAuthority('book:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        bookService.deleteBook(id); return Result.success();
    }
    @OperationLog(module = "book", operation = "修改图书状态")
    @PutMapping("/{id}/status") @PreAuthorize("hasAuthority('book:status')")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        Object status = req.get("status");
        bookService.changeStatus(id, status != null ? ((Number) status).intValue() : null);
        return Result.success();
    }
    @OperationLog(module = "book", operation = "上传图书封面")
    @PostMapping("/{id}/cover") @PreAuthorize("hasAuthority('book:edit')")
    public Result<Map<String, String>> uploadCover(@PathVariable Long id, @RequestParam("file") MultipartFile file) throws Exception {
        return Result.success(Map.of("coverUrl", bookService.uploadCover(id, file)));
    }
    @OperationLog(module = "book", operation = "导入图书")
    @PostMapping("/import") @PreAuthorize("hasAuthority('book:import')")
    public Result<Map<String, Object>> importBooks(@RequestParam("file") MultipartFile file) throws Exception {
        return Result.success(bookService.importBooks(file));
    }
    @GetMapping("/export") @PreAuthorize("hasAuthority('book:export')")
    public void exportBooks(@RequestParam(required = false) String keyword, HttpServletResponse response) throws Exception {
        bookService.exportBooks(response, keyword);
    }

    @GetMapping
    public Result<Map<String, Object>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) String isbn,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long publisherId,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String yearStart,
            @RequestParam(required = false) String yearEnd,
            @RequestParam(required = false, name = "availableOnly") Boolean availableOnly,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.success(bookService.searchBooks(keyword, author, isbn, categoryId, publisherId, language, yearStart, yearEnd, availableOnly, sort, page, size));
    }
    @GetMapping("/hot") public Result<List<Map<String, Object>>> hot(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(bookService.getHotBooks(limit));
    }
    @GetMapping("/new-arrivals") public Result<List<Map<String, Object>>> newArrivals(@RequestParam(defaultValue = "30") int days,
            @RequestParam(defaultValue = "10") int limit) {
        return Result.success(bookService.getNewArrivals(days, limit));
    }
    @GetMapping("/{id}") public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.success(bookService.getBookDetail(id));
    }
    @GetMapping("/{id}/copies") public Result<List<Map<String, Object>>> copies(@PathVariable Long id) {
        return Result.success(bookService.getBookCopies(id));
    }

    // ==================== Copy Management ====================

    @OperationLog(module = "book", operation = "新增图书副本")
    @PostMapping("/{id}/copies")
    @PreAuthorize("hasAuthority('book:edit')")
    public Result<Map<String, Object>> addCopy(@PathVariable Long id, @RequestBody Map<String, Object> req) {
        return Result.success(bookService.addBookCopy(id, req));
    }

    @OperationLog(module = "book", operation = "删除图书副本")
    @DeleteMapping("/copies/{copyId}")
    @PreAuthorize("hasAuthority('book:edit')")
    public Result<Void> deleteCopy(@PathVariable Long copyId) {
        bookService.deleteBookCopy(copyId);
        return Result.success();
    }
}
