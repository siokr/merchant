package com.sim.merchant.service;

import com.sim.merchant.domain.PlayerPartner;
import com.sim.merchant.mapper.PlayerPartnerMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PartnerService {

    private final PlayerPartnerMapper playerPartnerMapper;

    public List<PlayerPartner> getPartners(Integer userId) {
        return playerPartnerMapper.findByUserId(userId);
    }

    @Transactional
    public PlayerPartner hire(Integer userId, String partnerType, String partnerName,
                               String effectType, BigDecimal effectValue) {
        // 找空槽位
        Integer emptySlot = null;
        for (int i = 1; i <= 3; i++) {
            if (playerPartnerMapper.findBySlot(userId, i) == null) {
                emptySlot = i;
                break;
            }
        }
        if (emptySlot == null) throw new RuntimeException("伙伴槽位已满(3个)，请先解雇一个");

        PlayerPartner p = new PlayerPartner();
        p.setUserId(userId);
        p.setSlotIndex(emptySlot);
        p.setPartnerType(partnerType);
        p.setPartnerName(partnerName);
        p.setEffectType(effectType);
        p.setEffectValue(effectValue);
        p.setAcquireDesc("通过事件获得");
        playerPartnerMapper.insert(p);
        return p;
    }

    @Transactional
    public PlayerPartner replace(Integer userId, Integer slotIndex, String partnerType,
                                  String partnerName, String effectType,
                                  BigDecimal effectValue) {
        PlayerPartner existing = playerPartnerMapper.findBySlot(userId, slotIndex);
        if (existing != null) playerPartnerMapper.deleteById(existing.getId());

        PlayerPartner p = new PlayerPartner();
        p.setUserId(userId);
        p.setSlotIndex(slotIndex);
        p.setPartnerType(partnerType);
        p.setPartnerName(partnerName);
        p.setEffectType(effectType);
        p.setEffectValue(effectValue);
        p.setAcquireDesc("替换获得");
        playerPartnerMapper.insert(p);
        return p;
    }

    @Transactional
    public void dismiss(Integer userId, Integer partnerId) {
        PlayerPartner p = playerPartnerMapper.selectById(partnerId);
        if (p == null || !p.getUserId().equals(userId))
            throw new RuntimeException("伙伴不存在");
        playerPartnerMapper.deleteById(partnerId);
    }
}
