package com.example.mapper;

import com.example.entity.Employee;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;



public interface EmployeeMapper {
    /**
     *插入新增
     */
    void insert(Employee employee);

    @Select("select * from employee where username=#{username}")
    Employee selectByUsername(String username);

    @Select("select * from employee where id = #{id}")
    Employee selectById(Integer id);

    @Update("update employee set name = #{name}, avatar = #{avatar}, sex = #{sex} where id = #{id}")
    void updateOwnProfile(Employee employee);

    /**
     *查询
     */
    @Select("select * from employee")
    List<Employee> selectAll();

    @Select("select * from employee where name like concat('%',#{name},'%')")
    List<Employee> selectByName(String name);

    /**
     *更新
     */
    void updateById(Employee employee);

    @Delete("delete from employee where id=#{id}")
    void deleteById(Integer id);
}
