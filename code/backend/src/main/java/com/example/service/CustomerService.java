package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.entity.Customer;
import com.example.entity.Customer;
import com.example.entity.Account;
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
        if(ObjectUtil.isEmpty(customer.getPassword())){
            customer.setPassword("123456");   /*默认密码*/
        }
        if(ObjectUtil.isEmpty(customer.getName())){
            customer.setName(customer.getUsername());   /*默认名字*/
        }
        customer.setRole("CUSTOMER");
        customerMapper.insert(customer);
    }


    public void updateById(Customer customer) {
        customerMapper.updateById(customer);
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
        customerMapper.deleteById(id);
    }

    /**
     * 登录
     */
    public Customer login(Account account) {
        Customer dbCustomer = customerMapper.selectByUsername(account.getUsername());
        if (ObjectUtil.isNull(dbCustomer)) {
            throw new CustomException("用户不存在");
        }
        if (!account.getPassword().equals(dbCustomer.getPassword())) {
            throw new CustomException("账号或密码错误");
        }
        return dbCustomer;
    }

    /**
     * 注册
     */
    public void register(Account account) {
        Customer customer = new Customer();
        customer.setUsername(account.getUsername());
        customer.setPassword(account.getPassword());
        add(customer);
    }

    
    /**
     * 修改密码
     */
    public void updatePassword(Account account) {
        Customer dbCustomer = customerMapper.selectByUsername(account.getUsername());
        if (ObjectUtil.isNull(dbCustomer)) {
            throw new CustomException("用户不存在");
        }
        if (!account.getPassword().equals(dbCustomer.getPassword())) {
            throw new CustomException("原密码错误");
        }
        dbCustomer.setPassword(account.getNewPassword());
        customerMapper.updateById(dbCustomer);
    }

    public Customer getByName(String name) {
        return customerMapper.getByName(name);
    }
}
