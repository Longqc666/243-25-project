package com.example.mapper;

import com.example.entity.Customer;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CustomerMapper {
    /**
     *插入新增
     */
    void insert(Customer customer);

    @Select("select * from customer where username=#{username}")
    Customer selectByUsername(String username);

    /**
     *查询
     */
    @Select("select * from customer")
    List<Customer> selectAll();

    @Select("select * from customer where name like concat('%',#{name},'%')")
    List<Customer> selectByName(String name);

    /**
     *更新
     */
    void updateById(Customer customer);

    @Delete("delete from customer where id=#{id}")
    void deleteById(Integer id);

    /**
     * 获取顾客id
     */
    @Select("select * from customer where name like concat('%',#{name},'%')")
    Customer getByName(String name);
}
