package org.jeecg.modules.book.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.book.dto.BookProgressDTO;
import org.jeecg.modules.book.entity.CoBook;
import org.jeecg.modules.book.entity.CoBookCategory;
import org.jeecg.modules.book.entity.CoBookProgress;
import org.jeecg.modules.book.util.BookIds;
import org.jeecg.modules.book.vo.BookCategoryVo;
import org.jeecg.modules.book.vo.BookHomeVo;
import org.jeecg.modules.book.vo.BookItemVo;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.servlet.http.HttpServletResponse;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookAppService {

    private final CoBookCategoryService categoryService;
    private final CoBookService bookService;
    private final CoBookProgressService progressService;
    private final IFdUserService userService;

    public List<BookCategoryVo> categories() {
        List<CoBookCategory> rows = categoryService.lambdaQuery()
                .eq(CoBookCategory::getStatus, 1)
                .orderByAsc(CoBookCategory::getSortNo)
                .list();
        List<BookCategoryVo> list = new ArrayList<>();
        for (CoBookCategory row : rows) {
            list.add(toCategoryVo(row));
        }
        return list;
    }

    public BookHomeVo home(String authorization) {
        FdUser user = optionalUser(authorization);
        Map<String, String> names = categoryNames();
        Map<String, CoBookProgress> progressMap = user == null ? Map.of() : progressMap(user.getId());
        BookHomeVo home = new BookHomeVo();
        home.setCategories(categories());
        home.setWeekly(toList(bookService.lambdaQuery()
                .eq(CoBook::getStatus, 1)
                .eq(CoBook::getRecommend, 1)
                .orderByAsc(CoBook::getSortNo)
                .orderByDesc(CoBook::getUpdateTime)
                .last("limit 5")
                .list(), names, progressMap, false));
        home.setFeatured(toList(bookService.lambdaQuery()
                .eq(CoBook::getStatus, 1)
                .eq(CoBook::getFeatured, 1)
                .orderByAsc(CoBook::getSortNo)
                .orderByDesc(CoBook::getUpdateTime)
                .last("limit 12")
                .list(), names, progressMap, false));
        if (user != null && !progressMap.isEmpty()) {
            List<CoBookProgress> recents = progressService.lambdaQuery()
                    .eq(CoBookProgress::getUserId, user.getId())
                    .orderByDesc(CoBookProgress::getUpdateTime)
                    .last("limit 8")
                    .list();
            for (CoBookProgress row : recents) {
                CoBook book = bookService.getById(row.getBookId());
                if (book == null || book.getStatus() == null || book.getStatus() != 1) {
                    continue;
                }
                home.setContinueReading(toVo(book, names, row, false));
                break;
            }
        }
        return home;
    }

    public IPage<BookItemVo> list(String categoryId, String tab, String q, String filter, Integer pageNo, Integer pageSize,
                                  String authorization) {
        FdUser user = optionalUser(authorization);
        Map<String, CoBookProgress> progressMap = user == null ? Map.of() : progressMap(user.getId());
        Map<String, String> names = categoryNames();
        int no = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 50);

        LambdaQueryWrapper<CoBook> qw = onSaleQuery();
        if (StringUtils.isNotBlank(categoryId)) {
            CoBookCategory cat = categoryService.getById(categoryId);
            String catName = cat == null ? null : cat.getName();
            qw.and(w -> {
                w.eq(CoBook::getCategoryId, categoryId);
                // 兼容历史数据：只写了标签没写分类ID的图书
                if (StringUtils.isNotBlank(catName)) {
                    w.or().eq(CoBook::getTag, catName);
                }
            });
        }
        if ("featured".equals(tab)) {
            qw.eq(CoBook::getFeatured, 1);
        } else if ("weekly".equals(tab)) {
            qw.eq(CoBook::getRecommend, 1);
        }
        if (StringUtils.isNotBlank(q)) {
            qw.and(w -> w.like(CoBook::getTitle, q.trim())
                    .or().like(CoBook::getAuthorName, q.trim())
                    .or().like(CoBook::getSubtitle, q.trim()));
        }
        if ("rank".equals(tab) || "hot".equals(filter)) {
            qw.orderByDesc(CoBook::getViewCount).orderByAsc(CoBook::getSortNo);
        } else if ("new".equals(filter)) {
            qw.orderByDesc(CoBook::getCreateTime).orderByAsc(CoBook::getSortNo);
        } else {
            qw.orderByAsc(CoBook::getSortNo).orderByDesc(CoBook::getUpdateTime);
        }
        IPage<CoBook> page = bookService.page(new Page<>(no, size), qw);
        Page<BookItemVo> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(toList(page.getRecords(), names, progressMap, false));
        return out;
    }

    public BookItemVo detail(String id, String authorization) {
        CoBook book = mustOnSale(id);
        book.setViewCount((book.getViewCount() == null ? 0 : book.getViewCount()) + 1);
        bookService.updateById(book);
        FdUser user = optionalUser(authorization);
        CoBookProgress progress = null;
        if (user != null) {
            progress = progressService.lambdaQuery()
                    .eq(CoBookProgress::getUserId, user.getId())
                    .eq(CoBookProgress::getBookId, id)
                    .one();
        }
        return toVo(book, categoryNames(), progress, true);
    }

    /**
     * 服务端拉取 OSS/静态 PDF 并原样写出，避免浏览器跨域与生产 /__pdf_proxy 缺失。
     */
    public void streamPdf(String id, HttpServletResponse response) {
        CoBook book = mustOnSale(id);
        String raw = StringUtils.trimToEmpty(book.getPdfUrl());
        if (StringUtils.isBlank(raw)) {
            throw new JeecgBootException("图书暂未上架内容");
        }
        try {
            URL url = toFetchUrl(raw);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(180000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "CodeOffer-BookProxy/1.0");
            int code = conn.getResponseCode();
            if (code >= 400) {
                log.warn("图书 PDF 上游失败 bookId={} code={} url={}", id, code, url);
                throw new JeecgBootException("图书文件不可用 (" + code + ")");
            }
            String ct = conn.getContentType();
            if (StringUtils.isBlank(ct) || !ct.toLowerCase().contains("pdf")) {
                ct = "application/pdf";
            }
            response.setStatus(200);
            response.setContentType(ct);
            response.setHeader("Cache-Control", "public, max-age=3600");
            long len = conn.getContentLengthLong();
            if (len > 0) {
                response.setHeader("Content-Length", String.valueOf(len));
            }
            try (InputStream in = conn.getInputStream(); OutputStream out = response.getOutputStream()) {
                byte[] buf = new byte[8192];
                int n;
                boolean checked = false;
                while ((n = in.read(buf)) >= 0) {
                    if (!checked) {
                        checked = true;
                        if (n < 4 || buf[0] != '%' || buf[1] != 'P' || buf[2] != 'D' || buf[3] != 'F') {
                            throw new JeecgBootException("图书文件不是有效 PDF");
                        }
                    }
                    out.write(buf, 0, n);
                }
                out.flush();
            } finally {
                conn.disconnect();
            }
        } catch (JeecgBootException e) {
            throw e;
        } catch (Exception e) {
            log.error("图书 PDF 转发失败 bookId={} url={}", id, raw, e);
            throw new JeecgBootException("图书文件下载失败");
        }
    }

    /** 相对路径走本机静态；绝对 URL 对 path 做 ASCII 编码（中文文件名） */
    private URL toFetchUrl(String raw) throws Exception {
        String value = raw.trim();
        if (value.startsWith("//")) {
            value = "https:" + value;
        }
        if (value.startsWith("http://") || value.startsWith("https://")) {
            URL u = new URL(value);
            URI uri = new URI(u.getProtocol(), u.getUserInfo(), u.getHost(), u.getPort(), u.getPath(), u.getQuery(), u.getRef());
            return URI.create(uri.toASCIIString()).toURL();
        }
        // 相对路径：交给前端同源静态或需配置域名；此处仅支持 http(s)
        throw new JeecgBootException("图书文件地址无效");
    }

    @Transactional
    public BookItemVo saveProgress(String id, String authorization, BookProgressDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        CoBook book = mustOnSale(id);
        int pageCount = dto == null || dto.getPageCount() == null ? 0 : Math.max(dto.getPageCount(), 0);
        int pageIndex = dto == null || dto.getPageIndex() == null ? 0 : Math.max(dto.getPageIndex(), 0);
        if (pageCount > 0 && pageIndex >= pageCount) {
            pageIndex = pageCount - 1;
        }
        int percent = pageCount <= 0 ? 0 : Math.min(100, (int) Math.round((pageIndex + 1) * 100.0 / pageCount));
        Date now = new Date();
        CoBookProgress row = progressService.lambdaQuery()
                .eq(CoBookProgress::getUserId, user.getId())
                .eq(CoBookProgress::getBookId, id)
                .one();
        if (row == null) {
            row = new CoBookProgress();
            row.setId(BookIds.snowflake());
            row.setUserId(user.getId());
            row.setBookId(id);
            row.setCreateTime(now);
        }
        row.setPageIndex(pageIndex);
        row.setPageCount(pageCount);
        row.setPercent(percent);
        row.setUpdateTime(now);
        progressService.saveOrUpdate(row);
        if (pageCount > 0 && (book.getPageCount() == null || book.getPageCount() <= 0)) {
            book.setPageCount(pageCount);
            bookService.updateById(book);
        }
        return toVo(book, categoryNames(), row, false);
    }

    private LambdaQueryWrapper<CoBook> onSaleQuery() {
        return new LambdaQueryWrapper<CoBook>().eq(CoBook::getStatus, 1);
    }

    private CoBook mustOnSale(String id) {
        CoBook book = bookService.getById(id);
        if (book == null || book.getStatus() == null || book.getStatus() != 1) {
            throw new JeecgBootException("图书不存在");
        }
        if (StringUtils.isBlank(book.getPdfUrl())) {
            throw new JeecgBootException("图书暂未上架内容");
        }
        return book;
    }

    private List<BookItemVo> toList(List<CoBook> rows, Map<String, String> names,
                                    Map<String, CoBookProgress> progressMap, boolean withFile) {
        List<BookItemVo> list = new ArrayList<>();
        for (CoBook row : rows) {
            list.add(toVo(row, names, progressMap.get(row.getId()), withFile));
        }
        return list;
    }

    private BookItemVo toVo(CoBook row, Map<String, String> names, CoBookProgress progress, boolean withFile) {
        BookItemVo vo = new BookItemVo();
        vo.setId(row.getId());
        vo.setCategoryId(row.getCategoryId());
        vo.setCategoryName(names.getOrDefault(row.getCategoryId(), ""));
        vo.setTitle(row.getTitle());
        vo.setSubtitle(row.getSubtitle());
        vo.setAuthorName(row.getAuthorName());
        vo.setCoverUrl(row.getCoverUrl());
        vo.setQuoteText(row.getQuoteText());
        vo.setTag(row.getTag());
        vo.setPageCount(row.getPageCount() == null ? 0 : row.getPageCount());
        vo.setViewCount(row.getViewCount() == null ? 0 : row.getViewCount());
        vo.setLikeCount(row.getLikeCount() == null ? 0 : row.getLikeCount());
        vo.setRecommend(row.getRecommend() != null && row.getRecommend() == 1);
        vo.setFeatured(row.getFeatured() != null && row.getFeatured() == 1);
        if (progress != null) {
            vo.setLastPage(progress.getPageIndex());
            vo.setPercent(progress.getPercent());
            if (progress.getPageCount() != null && progress.getPageCount() > 0) {
                vo.setPageCount(progress.getPageCount());
            }
        }
        if (withFile) {
            vo.setFileUrl(row.getPdfUrl());
        }
        return vo;
    }

    private BookCategoryVo toCategoryVo(CoBookCategory row) {
        BookCategoryVo vo = new BookCategoryVo();
        vo.setId(row.getId());
        vo.setName(row.getName());
        vo.setIcon(row.getIcon());
        vo.setIntro(StringUtils.isNotBlank(row.getRemark()) ? row.getRemark() : defaultIntro(row.getName()));
        long count = bookService.lambdaQuery()
                .eq(CoBook::getCategoryId, row.getId())
                .eq(CoBook::getStatus, 1)
                .count();
        vo.setBookCount((int) count);
        return vo;
    }

    private String defaultIntro(String name) {
        if ("Java".equals(name)) {
            return "企业级开发首选";
        }
        if ("数据库".equals(name)) {
            return "数据存储与管理";
        }
        if ("微服务".equals(name)) {
            return "分布式架构实践";
        }
        if (name != null && name.contains("AI")) {
            return "大模型与人工智能";
        }
        if ("算法".equals(name)) {
            return "提升编程思维";
        }
        if ("前端".equals(name)) {
            return "构建精美的用户界面";
        }
        if ("DevOps".equals(name)) {
            return "从开发到交付";
        }
        if ("移动端".equals(name)) {
            return "iOS / Android 开发";
        }
        return "精选技术图书";
    }

    private Map<String, String> categoryNames() {
        Map<String, String> map = new HashMap<>();
        for (CoBookCategory row : categoryService.list()) {
            map.put(row.getId(), row.getName());
        }
        return map;
    }

    private Map<String, CoBookProgress> progressMap(Long userId) {
        Map<String, CoBookProgress> map = new HashMap<>();
        List<CoBookProgress> rows = progressService.lambdaQuery()
                .eq(CoBookProgress::getUserId, userId)
                .list();
        for (CoBookProgress row : rows) {
            map.put(row.getBookId(), row);
        }
        return map;
    }

    private FdUser optionalUser(String authorization) {
        if (StringUtils.isBlank(authorization)) {
            return null;
        }
        try {
            return userService.requireActiveUser(authorization);
        } catch (Exception e) {
            return null;
        }
    }
}
