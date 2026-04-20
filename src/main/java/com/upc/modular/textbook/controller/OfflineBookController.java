package com.upc.modular.textbook.controller;

import com.upc.common.responseparam.R;
import com.upc.modular.textbook.entity.OfflineBook;
import com.upc.modular.textbook.service.IOfflineBookService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 离线教材包 控制器
 */
@RestController
@RequestMapping("/offline-book-client")
@Api(tags = "离线教材包管理")
public class OfflineBookController {

    @Autowired
    private IOfflineBookService offlineBookService;

    @PostMapping("/import-public")
    @ApiOperation("公共导入离线教材ZIP包（无需登录）")
    public R<OfflineBook> importPublic(
            @ApiParam("ZIP文件") @RequestParam("file") MultipartFile file,
            @ApiParam("解压密码（可选）") @RequestParam(value = "password", required = false) String password) {
        OfflineBook result = offlineBookService.importPublicOfflineBook(file, password);
        return R.ok(result);
    }

    @GetMapping("/list-public")
    @ApiOperation("获取公共离线教材列表（无需登录）")
    public R<List<OfflineBook>> listPublic() {
        List<OfflineBook> list = offlineBookService.listPublicOfflineBooks();
        return R.ok(list);
    }

    @PostMapping("/delete-public/{id}")
    @ApiOperation("删除公共离线教材（无需登录）")
    public R<String> deletePublic(@PathVariable("id") Long id) {
        offlineBookService.deleteOfflineBook(id);
        return R.ok("删除成功");
    }

    @PostMapping("/import")
    @ApiOperation("导入离线教材ZIP包")
    public R<OfflineBook> importOfflineBook(
            @ApiParam("ZIP文件") @RequestParam("file") MultipartFile file,
            @ApiParam("解压密码（可选）") @RequestParam(value = "password", required = false) String password) {
        OfflineBook result = offlineBookService.importOfflineBook(file, password);
        return R.ok(result);
    }

    @GetMapping("/list")
    @ApiOperation("获取离线教材列表")
    public R<List<OfflineBook>> list() {
        List<OfflineBook> list = offlineBookService.listByCurrentUser();
        return R.ok(list);
    }

    @GetMapping("/read/{id}")
    @ApiOperation("获取离线教材阅读地址")
    public R<OfflineBook> read(@PathVariable("id") Long id) {
        OfflineBook offlineBook = offlineBookService.getOfflineBookById(id);
        return R.ok(offlineBook);
    }

    @PostMapping("/delete/{id}")
    @ApiOperation("删除离线教材")
    public R<String> delete(@PathVariable("id") Long id) {
        offlineBookService.deleteOfflineBook(id);
        return R.ok("删除成功");
    }
}
