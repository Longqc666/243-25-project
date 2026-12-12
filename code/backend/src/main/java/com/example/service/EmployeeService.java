package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.auth.Passwords;
import com.example.entity.Employee;
import com.example.exception.CustomException;
import com.example.mapper.EmployeeMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 员工业务处理
 **/

@Service
public class EmployeeService {

    @Resource
    private EmployeeMapper employeeMapper;
    public void add(Employee employee) {
        Employee dbEmployee =employeeMapper.selectByUsername(employee.getUsername());
        if(ObjectUtil.isNotNull(dbEmployee)){
            throw new CustomException("已存在此账号");
        }
        employee.setPassword(Passwords.encode(employee.getPassword()));
        employee.setRole("EMPLOYEE");
        employeeMapper.insert(employee);
    }


    public void updateById(Employee employee) {
        employeeMapper.updateById(employee);
    }

    public void updateOwnProfile(Employee employee) {
        employeeMapper.updateOwnProfile(employee);
    }

    public PageInfo<Employee> selectPage(Employee employee,Integer pageNum, Integer pageSize) {
        List<Employee> list;
        PageHelper.startPage(pageNum,pageSize);
        if(ObjectUtil.isNotNull(employee.getName())){
            list=employeeMapper.selectByName(employee.getName());
        }else {
            list = employeeMapper.selectAll();
        }
        return PageInfo.of(list);
    }


    public void deleteById(Integer id) {
        employeeMapper.deleteById(id);
    }

    
}
