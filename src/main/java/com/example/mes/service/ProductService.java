package com.example.mes.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.mes.common.BusinessException;
import com.example.mes.entity.Product;
import com.example.mes.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;

    public IPage<Product> page(long page, long size, String keyword) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(Product::getCode, keyword).or().like(Product::getName, keyword));
        }
        wrapper.orderByAsc(Product::getId);
        return productMapper.selectPage(new Page<>(page, size), wrapper);
    }

    public Product create(Product product) {
        if (product.getStatus() == null) {
            product.setStatus(1);
        }
        if (product.getUnit() == null || product.getUnit().isBlank()) {
            product.setUnit("件");
        }
        productMapper.insert(product);
        return product;
    }

    public Product update(Long id, Product product) {
        if (productMapper.selectById(id) == null) {
            throw new BusinessException(404, "产品不存在");
        }
        product.setId(id);
        productMapper.updateById(product);
        return productMapper.selectById(id);
    }

    public void delete(Long id) {
        if (productMapper.deleteById(id) == 0) {
            throw new BusinessException(404, "产品不存在");
        }
    }
}
