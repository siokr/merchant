package com.sim.merchant.service;

import com.sim.merchant.domain.User;
import com.sim.merchant.domain.dto.PlayerStatsDTO;
import com.sim.merchant.mapper.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlayerStatService {

    private final UserMapper userMapper;
    private final PlayerGoodsMapper playerGoodsMapper;
    private final PlayerPartnerMapper playerPartnerMapper;
    private final PlayerItemMapper playerItemMapper;
    private final CityMapper cityMapper;

    public PlayerStatsDTO aggregate(Integer userId) {
        User user = userMapper.findUserById(userId);
        if (user == null) throw new RuntimeException("用户不存在");

        PlayerStatsDTO dto = new PlayerStatsDTO();
        dto.setMoney(user.getMoney());
        dto.setStamina(user.getStamina());
        dto.setMaxStamina(user.getMaxStamina());
        dto.setLuck(user.getLuck());
        dto.setCharm(user.getCharm());
        dto.setPerception(user.getPerception());
        dto.setCarryingCapacity(user.getCarryingCapacity());
        dto.setCurrentCityId(user.getCurrentCityId());
        dto.setTitle(user.getTitle() != null ? user.getTitle() : "行脚商人");
        dto.setTravelCount(user.getTravelCount() != null ? user.getTravelCount() : 0);

        // 年度报告与天数系统
        dto.setTotalDays(user.getTotalDays() != null ? user.getTotalDays() : 0);
        dto.setYearNumber(user.getYearNumber() != null ? user.getYearNumber() : 1);
        dto.setYearStartDays(user.getYearStartDays() != null ? user.getYearStartDays() : 0);
        int daysUntil = 360 - ((dto.getTotalDays() - dto.getYearStartDays()) % 360);
        if (daysUntil == 360) daysUntil = 0;
        dto.setDaysUntilSettlement(daysUntil);

        // 聚合伙伴增益
        BigDecimal guardBonus = playerPartnerMapper.sumEffectByType(userId, "guard");
        BigDecimal tradeBonus = playerPartnerMapper.sumEffectByType(userId, "trade");
        dto.setGuardBonus(guardBonus != null ? guardBonus : BigDecimal.ZERO);
        dto.setTradeBonus(tradeBonus != null ? tradeBonus : BigDecimal.ZERO);

        // 聚合道具装备增益
        BigDecimal cargoBonus = playerItemMapper.sumEquipEffectByType(userId, "cargo");
        BigDecimal qualityBonus = playerItemMapper.sumEquipEffectByType(userId, "quality");
        dto.setCargoBonus(cargoBonus != null ? cargoBonus : BigDecimal.ZERO);
        dto.setQualityBonus(qualityBonus != null ? qualityBonus : BigDecimal.ZERO);

        // 计算有效值
        dto.setEffectiveCarryingCapacity(
            user.getCarryingCapacity() != null
                ? user.getCarryingCapacity().add(cargoBonus != null ? cargoBonus : BigDecimal.ZERO)
                : (cargoBonus != null ? cargoBonus : BigDecimal.ZERO)
        );
        dto.setEffectiveCharm(
            BigDecimal.valueOf(user.getCharm() != null ? user.getCharm() : 0)
                .add(tradeBonus != null ? tradeBonus : BigDecimal.ZERO)
        );
        dto.setEffectiveLuck(user.getLuck() != null ? user.getLuck() : 5);
        BigDecimal luckBonus = playerItemMapper.sumEquipEffectByType(userId, "luck");
        if (luckBonus != null) {
            dto.setEffectiveLuck(dto.getEffectiveLuck() + luckBonus.intValue());
        }

        // 计算已用负重
        var goodsList = playerGoodsMapper.findPlayerGoodsForEvent(userId);
        double usedWeight = 0;
        if (goodsList != null) {
            for (var g : goodsList) {
                BigDecimal weight = (BigDecimal) g.get("weight");
                Integer qty = (Integer) g.get("quantity");
                if (weight != null && qty != null) {
                    usedWeight += weight.doubleValue() * qty;
                }
            }
        }
        dto.setUsedCapacity(BigDecimal.valueOf(usedWeight).setScale(2, RoundingMode.HALF_UP));

        // 城市名称
        if (user.getCurrentCityId() != null) {
            var city = cityMapper.selectById(user.getCurrentCityId());
            dto.setCurrentCityName(city != null ? city.getName() : "未知");
        }

        // 属性来源明细
        var partners = playerPartnerMapper.findByUserId(userId);
        var items = playerItemMapper.findByUserId(userId);

        List<PlayerStatsDTO.BonusDetail> cargoDetails = new ArrayList<>();
        List<PlayerStatsDTO.BonusDetail> tradeDetails = new ArrayList<>();
        List<PlayerStatsDTO.BonusDetail> guardDetails = new ArrayList<>();

        for (var p : partners) {
            var detail = new PlayerStatsDTO.BonusDetail();
            detail.setSourceName(p.getPartnerName());
            detail.setSourceType("partner");
            detail.setEffectValue(p.getEffectValue());
            if ("guard".equals(p.getEffectType())) guardDetails.add(detail);
            else if ("trade".equals(p.getEffectType())) tradeDetails.add(detail);
        }
        for (var item : items) {
            var detail = new PlayerStatsDTO.BonusDetail();
            detail.setSourceName(item.getItemName());
            detail.setSourceType("item");
            detail.setEffectValue(item.getEffectValue());
            if ("cargo".equals(item.getEffectType())) cargoDetails.add(detail);
        }
        dto.setCargoDetails(cargoDetails);
        dto.setTradeDetails(tradeDetails);
        dto.setGuardDetails(guardDetails);

        return dto;
    }
}
