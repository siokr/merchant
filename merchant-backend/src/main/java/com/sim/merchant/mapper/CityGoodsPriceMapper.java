package com.sim.merchant.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sim.merchant.domain.CityGoodsPrice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface CityGoodsPriceMapper extends BaseMapper<CityGoodsPrice> {

    /**
     * 当前城市商品列表。
     *
     * <p>必须带上 {@code cgp.max_supply}：PriceService 依赖它计算稀缺度，
     * 缺列时会静默回退到硬编码的 100，导致「库存越低价格越高」的机制完全失效。</p>
     */
    @Select("SELECT g.id AS goodsId, g.name AS goodsName, g.category, g.weight, g.fragility, g.legality, " +
            "cgp.buy_price, cgp.sell_price, cgp.supply, cgp.max_supply AS maxSupply " +
            "FROM city_goods_price cgp " +
            "JOIN goods g ON cgp.goods_id = g.id " +
            "WHERE cgp.city_id = #{cityId}")
    List<Map<String, Object>> findGoodsByCity(@Param("cityId") Integer cityId);

    // 查询某商品在所有其他城市的最高卖价（用于跨城比价）
    @Select("SELECT c.name AS cityName, cgp.sell_price AS sellPrice " +
            "FROM city_goods_price cgp JOIN city c ON cgp.city_id = c.id " +
            "WHERE cgp.goods_id = #{goodsId} AND cgp.city_id != #{currentCityId} " +
            "ORDER BY cgp.sell_price DESC LIMIT 1")
    Map<String, Object> findBestSellCity(@Param("goodsId") Integer goodsId,
                                         @Param("currentCityId") Integer currentCityId);

    // 查询某商品在所有城市的买入价（用于计算价格等级）
    @Select("SELECT cgp.buy_price FROM city_goods_price cgp WHERE cgp.goods_id = #{goodsId}")
    List<BigDecimal> findAllBuyPrices(@Param("goodsId") Integer goodsId);

    // 全市场概览：所有城市×商品价格矩阵
    @Select("SELECT c.id AS cityId, c.name AS cityName, c.region, " +
            "g.id AS goodsId, g.name AS goodsName, g.category, g.weight, " +
            "cgp.buy_price, cgp.sell_price, cgp.supply " +
            "FROM city c " +
            "CROSS JOIN goods g " +
            "LEFT JOIN city_goods_price cgp ON cgp.city_id = c.id AND cgp.goods_id = g.id " +
            "ORDER BY c.id, g.id")
    List<Map<String, Object>> findMarketOverview();

    // 供给恢复：所有 supply < max_supply 的记录恢复指定比例
    @org.apache.ibatis.annotations.Update(
        "UPDATE city_goods_price SET supply = LEAST(max_supply, supply + CEIL(max_supply * #{rate})) " +
        "WHERE supply < max_supply AND max_supply IS NOT NULL")
    int regenAllSupplies(@Param("rate") double rate);

    // 供给恢复降级方案：使用固定 maxSupply（max_supply 列不存在时）
    @org.apache.ibatis.annotations.Update(
        "UPDATE city_goods_price SET supply = LEAST(#{maxSupply}, supply + CEIL(#{maxSupply} * #{rate})) " +
        "WHERE supply < #{maxSupply}")
    int regenAllSuppliesFallback(@Param("rate") double rate, @Param("maxSupply") int maxSupply);
}
