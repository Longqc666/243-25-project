package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.entity.Account;
import com.example.entity.Flower;
import com.example.exception.CustomException;
import com.example.mapper.FlowerMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 花朵商品业务处理
 **/

@Service
public class FlowerService {

    @Resource
    private FlowerMapper flowerMapper;


    public void add(Flower flower) {
        Flower dbFlower =flowerMapper.addByName(flower.getName());
        if(ObjectUtil.isNotNull(dbFlower)){
            throw new CustomException("已存在此花");
        }
        if(ObjectUtil.isEmpty(flower.getStock())){
            flower.setStock(0);
        }
        flowerMapper.insert(flower);
    }


    public void updateById(Flower flower) {
        flowerMapper.updateById(flower);
    }


    public PageInfo<Flower> selectPage(Flower flower,Integer pageNum, Integer pageSize) {
        List<Flower> list;
        PageHelper.startPage(pageNum,pageSize);
        if(ObjectUtil.isNotNull(flower.getName())){
            list=flowerMapper.selectByName(flower.getName());
        }else {
            list = flowerMapper.selectAll();
        }
        return PageInfo.of(list);
    }


    public void deleteById(Integer id) {
        flowerMapper.deleteById(id);
    }

}
