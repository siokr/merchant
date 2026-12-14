package com.sim.merchant.service;

import com.sim.merchant.domain.PlayerPartner;
import com.sim.merchant.mapper.PlayerPartnerMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 伙伴的查询与解雇。
 *
 * <p>伙伴的「获得」只发生在服务端规则内：旅行事件池（{@code TravelService.PARTNER_POOL}）
 * 或酒馆雇佣（{@code TavernService.hireGuard}）。整改前这里还有
 * {@code hire}/{@code replace} 两个接受客户端 effectValue 的方法，已删除（ROADMAP T1.3）。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PartnerService {

    private final PlayerPartnerMapper playerPartnerMapper;

    public List<PlayerPartner> getPartners(Integer userId) {
        return playerPartnerMapper.findByUserId(userId);
    }

    @Transactional
    public void dismiss(Integer userId, Integer partnerId) {
        PlayerPartner p = playerPartnerMapper.selectById(partnerId);
        if (p == null || !p.getUserId().equals(userId)) {
            throw new RuntimeException("伙伴不存在");
        }
        playerPartnerMapper.deleteById(partnerId);
    }
}
