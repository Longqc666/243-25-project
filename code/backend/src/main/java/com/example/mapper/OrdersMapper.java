package com.example.mapper;

import com.example.entity.Orders;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface OrdersMapper {
    List<Orders> selectPage(@Param("customerId") Integer customerId,
                            @Param("merchantId") Integer merchantId,
                            @Param("customerName") String customerName,
                            @Param("status") String status);
}
