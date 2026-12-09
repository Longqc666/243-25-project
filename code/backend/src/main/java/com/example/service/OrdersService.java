package com.example.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.unit.DataUnit;
import cn.hutool.core.util.ObjectUtil;
import com.example.entity.Orders;
import com.example.entity.Orders;
import com.example.exception.CustomException;
import com.example.mapper.OrdersMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 花朵商品业务处理
 **/

@Service
public class OrdersService {

    @Resource
    private OrdersMapper ordersMapper;


    public void updateById(Orders orders) {
        ordersMapper.updateById(orders);
    }



    public PageInfo<Orders> selectPage(Integer customerId,String role,Integer pageNum, Integer pageSize) {
        System.out.println("查询订单 - customerId: " + customerId);
        System.out.println("查询订单 - role: " + role);

        List<Orders> list;
        PageHelper.startPage(pageNum,pageSize);
        if("CUSTOMER".equals(role)){
            list=ordersMapper.selectByCustomerId(customerId);
        }else{
            if(customerId > 0){
                list=ordersMapper.selectByCustomerId(customerId);
            }else if(customerId == 0){
                list = ordersMapper.selectAll();
            }else{
                list = new ArrayList<>();
            }
        }
        return PageInfo.of(list);
    }


    public void deleteById(Integer id) {
        ordersMapper.deleteById(id);
    }


    public void add(Orders orders) {
        orders.setStatus("等待中");
        orders.setTime(DateUtil.now());
        ordersMapper.insert(orders);
    }
}
