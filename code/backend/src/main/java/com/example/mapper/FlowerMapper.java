package com.example.mapper;

import com.example.entity.Flower;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 操作 flower 相关数据接口。
 *
 * <p>列表查询走 XML 动态条件；单个查询用注解，保持与基线代码一致。</p>
 */
public interface FlowerMapper {

    /**
     * 新增；回填自增 id。
     */
    int insert(Flower flower);

    /**
     * 按主键更新，并用 version 做乐观锁；返回受影响行数，0 表示版本冲突。
     */
    int updateById(Flower flower);

    /**
     * 删除
     */
    @Delete("delete from flower where id = #{id}")
    int deleteById(Integer id);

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

    /**
     * 管理员视角：全量分页，可按花名、状态筛选。
     */
    List<Flower> selectPageAll(@Param("keyword") String keyword, @Param("status") String status);

    /**
     * 商家视角：只查本人花束，可按花名、状态筛选。
     */
    List<Flower> selectPageByMerchant(@Param("merchantId") int merchantId,
                                      @Param("keyword") String keyword,
                                      @Param("status") String status);

    /**
     * 同一商家下重名计数；更新时用 excludeId 排除自己。
     */
    int countByNameAndMerchant(@Param("name") String name,
                               @Param("merchantId") int merchantId,
                               @Param("excludeId") Integer excludeId);

    /**
     * 该花束是否已被订单明细引用；有历史订单的花束不能物理删除。
     */
    @Select("select count(*) from order_item where flower_id = #{flowerId}")
    int countOrderItems(@Param("flowerId") int flowerId);

}
