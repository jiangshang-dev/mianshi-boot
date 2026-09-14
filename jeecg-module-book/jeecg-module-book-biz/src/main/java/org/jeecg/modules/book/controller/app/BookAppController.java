package org.jeecg.modules.book.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.book.dto.BookProgressDTO;
import org.jeecg.modules.book.service.BookAppService;
import org.jeecg.modules.book.vo.BookCategoryVo;
import org.jeecg.modules.book.vo.BookHomeVo;
import org.jeecg.modules.book.vo.BookItemVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

@Tag(name = "码上Offer-技术图书")
@RestController
@RequestMapping("/api/book")
@RequiredArgsConstructor
public class BookAppController {

    private final BookAppService bookAppService;

    @AutoLog(value = "App图书-分类")
    @Operation(summary = "图书分类")
    @GetMapping("/categories")
    public Result<List<BookCategoryVo>> categories() {
        return Result.OK(bookAppService.categories());
    }

    @AutoLog(value = "App图书-首页")
    @Operation(summary = "书库首页聚合")
    @GetMapping("/home")
    public Result<BookHomeVo> home(@RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.OK(bookAppService.home(authorization));
    }

    @AutoLog(value = "App图书-列表")
    @Operation(summary = "图书列表")
    @GetMapping("/list")
    public Result<IPage<BookItemVo>> list(@RequestParam(required = false) String categoryId,
                                          @RequestParam(required = false) String tab,
                                          @RequestParam(required = false) String q,
                                          @RequestParam(required = false) String filter,
                                          @RequestParam(defaultValue = "1") Integer pageNo,
                                          @RequestParam(defaultValue = "20") Integer pageSize,
                                          @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.OK(bookAppService.list(categoryId, tab, q, filter, pageNo, pageSize, authorization));
    }

    @AutoLog(value = "App图书-详情")
    @Operation(summary = "图书详情（含阅读文件）")
    @GetMapping("/{id}")
    public Result<BookItemVo> detail(@PathVariable String id,
                                     @RequestHeader(value = "Authorization", required = false) String authorization) {
        return Result.OK(bookAppService.detail(id, authorization));
    }

    @AutoLog(value = "App图书-PDF文件")
    @Operation(summary = "图书 PDF 流（服务端转发，供 PC 阅读）")
    @GetMapping("/{id}/file")
    public void file(@PathVariable String id, HttpServletResponse response) {
        bookAppService.streamPdf(id, response);
    }

    @AutoLog(value = "App图书-进度")
    @Operation(summary = "保存阅读进度")
    @PostMapping("/{id}/progress")
    public Result<BookItemVo> progress(@PathVariable String id,
                                       @RequestHeader("Authorization") String authorization,
                                       @RequestBody BookProgressDTO dto) {
        return Result.OK(bookAppService.saveProgress(id, authorization, dto));
    }
}
