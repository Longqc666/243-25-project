package com.example.mapper;

import com.example.entity.Orders;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 操作orders相关数据接口
*/
public interface OrdersMapper {

    /**
      * 删除
    */
    @Delete("delete from orders where id = #{id}")
    int deleteById(Integer id);

    /**
      * 修改
    */
    int updateById(Orders orders);



    /**
      * 查询
    */
    @Select("select orders.*, customer.name as customerName " +
            "from orders, customer " +
            "where customer.id = orders.customerId")
    List<Orders> selectAll();

    @Select("select orders.*, customer.name as customerName " +
            "from orders, customer " +
            "where customerId = #{customerId} and customer.id = orders.customerId")
    List<Orders> selectByCustomerId(Integer customerId);


    /**
     *新增
     */
    void insert(Orders orders);
}