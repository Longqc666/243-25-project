package com.example.mapper;

import com.example.entity.Customer;
import com.example.entity.Employee;
import com.example.entity.Flower;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 操作flower相关数据接口
*/
public interface FlowerMapper {

    /**
      * 新增
    */
    int insert(Flower flower);

    @Select("select * from flower where name=#{name}")
    Flower addByName(String name);

    /**
      * 删除
    */
    @Delete("delete from flower where id = #{id}")
    int deleteById(Integer id);

    /**
      * 修改
    */
    int updateById(Flower flower);

    /**
      * 根据ID查询
    */
    @Select("select * from flower where id = #{id}")
    Flower selectById(Integer id);

    /**
      * 查询所有
    */
    @Select("select * from flower")
    List<Flower> selectAll();

    @Select("select * from flower where name like concat('%',#{name},'%')")
    List<Flower> selectByName(@Param("name") String name);



}