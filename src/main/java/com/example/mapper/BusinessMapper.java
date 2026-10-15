package com.example.mapper;

import com.example.entity.ProductTrace;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface BusinessMapper {
    List<ProductTrace> findProductTrace(@Param("productId") Integer productId);
    List<ProductTrace> findSupplierTrace(@Param("supplierId") Integer supplierId);
}
