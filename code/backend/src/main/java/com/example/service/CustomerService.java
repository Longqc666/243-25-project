package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.auth.Passwords;
import com.example.entity.Customer;
import com.example.exception.CustomException;
import com.example.mapper.CustomerMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 顾客业务处理
 **/

@Service
public class CustomerService {

    @Resource
    private CustomerMapper customerMapper;


    public void add(Customer customer) {
        Customer dbCustomer =customerMapper.selectByUsername(customer.getUsername());
        if(ObjectUtil.isNotNull(dbCustomer)){
            throw new CustomException("已存在此账号");
        }
        customer.setPassword(Passwords.encode(customer.getPassword()));
        if(ObjectUtil.isEmpty(customer.getName())){
            customer.setName(customer.getUsername());   /*默认名字*/
        }
        customer.setRole("CUSTOMER");
        customerMapper.insert(customer);
    }


    public void updateById(Customer customer) {
        customerMapper.updateById(customer);
    }

    public void updateOwnProfile(Customer customer) {
        customerMapper.updateOwnProfile(customer);
    }

    public PageInfo<Customer> selectPage(Customer customer,Integer pageNum, Integer pageSize) {
        List<Customer> list;
        PageHelper.startPage(pageNum,pageSize);
        if(ObjectUtil.isNotNull(customer.getName())){
            list=customerMapper.selectByName(customer.getName());
        }else {
            list = customerMapper.selectAll();
        }
        return PageInfo.of(list);
    }


    public void deleteById(Integer id) {
        if (customerMapper.deleteById(id) != 1) {
            throw new CustomException("顾客不存在或仍有关联订单，无法删除");
        }
    }
}
