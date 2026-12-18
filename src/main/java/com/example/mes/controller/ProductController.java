package com.example.mes.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.mes.annotation.OperationLog;
import com.example.mes.common.Result;
import com.example.mes.entity.Product;
import com.example.mes.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public Result<IPage<Product>> page(@RequestParam(defaultValue = "1") long page,
                                       @RequestParam(defaultValue = "10") long size,
                                       @RequestParam(required = false) String keyword) {
        return Result.success(productService.page(page, size, keyword));
    }

    @PostMapping
    @OperationLog("新增产品")
    public Result<Product> create(@Valid @RequestBody Product product) {
        return Result.success(productService.create(product));
    }

    @PutMapping("/{id}")
    @OperationLog("修改产品")
    public Result<Product> update(@PathVariable Long id, @Valid @RequestBody Product product) {
        return Result.success(productService.update(id, product));
    }

    @DeleteMapping("/{id}")
    @OperationLog("删除产品")
    public Result<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return Result.success("删除成功", null);
    }
}
