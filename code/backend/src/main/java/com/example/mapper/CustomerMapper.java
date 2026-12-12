package com.example.mapper;

import com.example.entity.Customer;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface CustomerMapper {
    /**
     *插入新增
     */
    void insert(Customer customer);

    @Select("select * from customer where username=#{username}")
    Customer selectByUsername(String username);

    @Select("select * from customer where id = #{id}")
    Customer selectById(Integer id);

    @Update("update customer set name = #{name}, avatar = #{avatar}, address = #{address}, phone = #{phone} where id = #{id}")
    void updateOwnProfile(Customer customer);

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

    @Delete("DELETE FROM customer WHERE id = #{id} AND NOT EXISTS " +
            "(SELECT 1 FROM orders WHERE customerId = #{id})")
    int deleteById(Integer id);
}
