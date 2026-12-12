package com.example.mapper;

import com.example.entity.Flower;
import com.example.entity.FlowerCatalogEntry;
import com.example.entity.FlowerSearchCriteria;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface FlowerQueryMapper {
    List<Flower> search(@Param("criteria") FlowerSearchCriteria criteria);

    List<String> findVisibleColors();

    List<String> findVisibleFestivals();

    FlowerCatalogEntry find(@Param("id") int id);
}
