package com.library.librarysystem.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.library.librarysystem.common.exception.BusinessException;
import com.library.librarysystem.entity.*;
import com.library.librarysystem.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final BookRecommendationMapper recommendationMapper;
    private final BookInfoMapper bookInfoMapper;
    private final BookCopyMapper bookCopyMapper;
    private final CategoryMapper categoryMapper;
    private final RedisCacheService redisCacheService;

    /** 读者端推荐列表：仅上架图书，按 sort ASC / id ASC */
    public List<Map<String, Object>> listForReader() {
        return redisCacheService.getOrCompute("recommendations:list", () -> buildList(true));
    }

    /** 管理端推荐列表：显示全部（含已下架） */
    public List<Map<String, Object>> listForAdmin() {
        return buildList(false);
    }

    private List<Map<String, Object>> buildList(boolean onlyOnShelf) {
        List<BookRecommendation> recs = recommendationMapper.selectList(
                new LambdaQueryWrapper<BookRecommendation>()
                        .orderByAsc(BookRecommendation::getSort)
                        .orderByAsc(BookRecommendation::getId));
        if (recs.isEmpty()) return List.of();

        Set<Long> bookIds = recs.stream().map(BookRecommendation::getBookInfoId).collect(Collectors.toSet());
        Map<Long, BookInfo> bookMap = new HashMap<>();
        if (!bookIds.isEmpty()) {
            bookInfoMapper.selectBatchIds(bookIds).forEach(b -> bookMap.put(b.getId(), b));
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (BookRecommendation rec : recs) {
            BookInfo book = bookMap.get(rec.getBookInfoId());
            if (book == null) continue;
            if (onlyOnShelf && book.getStatus() != null && book.getStatus() != 1) continue;
            Map<String, Object> item = new HashMap<>();
            item.put("id", rec.getId());
            item.put("bookInfoId", rec.getBookInfoId());
            item.put("sort", rec.getSort());
            item.put("remark", rec.getRemark());
            item.put("title", book.getTitle());
            item.put("author", book.getAuthor());
            item.put("coverUrl", book.getCoverUrl());
            item.put("rating", book.getRating());
            item.put("totalCopies", book.getTotalCopies() != null ? book.getTotalCopies() : 0);
            long avail = bookCopyMapper.selectCount(
                    new LambdaQueryWrapper<BookCopy>()
                            .eq(BookCopy::getBookId, book.getId())
                            .eq(BookCopy::getStatus, "in"));
            item.put("availableCopies", avail);
            if (book.getCategoryId() != null) {
                Category cat = categoryMapper.selectById(book.getCategoryId());
                item.put("categoryName", cat != null ? cat.getName() : null);
            }
            result.add(item);
        }
        return result;
    }

    @Transactional
    public Long create(Map<String, Object> req, Long createBy) {
        Object bookInfoIdRaw = req.get("bookInfoId");
        if (bookInfoIdRaw == null) throw new BusinessException("请选择要推荐的图书");
        Long bookInfoId = ((Number) bookInfoIdRaw).longValue();
        if (bookInfoMapper.selectById(bookInfoId) == null) {
            throw new BusinessException("图书不存在");
        }
        long exists = recommendationMapper.selectCount(
                new LambdaQueryWrapper<BookRecommendation>()
                        .eq(BookRecommendation::getBookInfoId, bookInfoId));
        if (exists > 0) {
            throw new BusinessException("该图书已在推荐列表中");
        }
        BookRecommendation rec = new BookRecommendation();
        rec.setBookInfoId(bookInfoId);
        rec.setSort(req.get("sort") != null ? ((Number) req.get("sort")).intValue() : 0);
        rec.setRemark(req.get("remark") != null ? String.valueOf(req.get("remark")) : null);
        rec.setCreateBy(createBy);
        recommendationMapper.insert(rec);
        redisCacheService.deleteByPrefix("recommendations:");
        return rec.getId();
    }

    @Transactional
    public void update(Long id, Map<String, Object> req) {
        BookRecommendation rec = recommendationMapper.selectById(id);
        if (rec == null) throw new BusinessException("推荐记录不存在");
        if (req.containsKey("sort")) rec.setSort(((Number) req.get("sort")).intValue());
        if (req.containsKey("remark")) rec.setRemark(String.valueOf(req.get("remark")));
        recommendationMapper.updateById(rec);
        redisCacheService.deleteByPrefix("recommendations:");
    }

    @Transactional
    public void delete(Long id) {
        if (recommendationMapper.selectById(id) == null) throw new BusinessException("推荐记录不存在");
        recommendationMapper.deleteById(id);
        redisCacheService.deleteByPrefix("recommendations:");
    }
}
