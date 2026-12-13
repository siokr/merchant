package com.sim.merchant.service;

import com.sim.merchant.domain.PlayerItem;
import com.sim.merchant.domain.User;
import com.sim.merchant.mapper.PlayerItemMapper;
import com.sim.merchant.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ItemService {

    /** 单次道具操作数量上限（与 Controller 的 @Max 保持一致） */
    private static final int MAX_ITEM_QUANTITY = 99;

    private final PlayerItemMapper playerItemMapper;
    private final UserMapper userMapper;

    public List<PlayerItem> getItems(Integer userId) {
        return playerItemMapper.findByUserId(userId);
    }

    @Transactional
    public void use(Integer userId, Integer itemId, Integer quantity) {
        validateQuantity(quantity);
        PlayerItem item = playerItemMapper.selectById(itemId);
        if (item == null || !item.getUserId().equals(userId))
            throw new RuntimeException("道具不存在");
        if (item.getIsConsumable() != 1)
            throw new RuntimeException("该道具不是消耗品");
        if (item.getQuantity() < quantity)
            throw new RuntimeException("道具数量不足");

        // === 根据效果类型实际生效 ===
        User user = userMapper.findUserById(userId);
        String effectType = item.getEffectType();
        BigDecimal effectValue = item.getEffectValue();

        switch (effectType) {
            case "heal" -> {
                // 疗伤药膏：当前effectValue=0，实际按+2体力处理
                int healAmount = effectValue.compareTo(BigDecimal.ZERO) > 0
                    ? effectValue.intValue() : 2;
                int newStamina = Math.min(user.getStamina() + healAmount * quantity,
                                          user.getMaxStamina());
                user.setStamina(newStamina);
                userMapper.updateUser(user);
            }
            case "luck" -> {
                // 幸运挂坠：已在 PlayerStatService 中通过装备槽位生效，
                // 消耗品型 luck 道具暂时以同样方式处理
            }
            // cargo/quality 型道具是装备型（非消耗品），不会进入use流程
        }

        if (playerItemMapper.reduceQuantity(itemId, quantity) == 0) {
            throw new RuntimeException("道具数量不足");
        }
        // 使用后如果 quantity <= 0，删除释放槽位
        PlayerItem after = playerItemMapper.selectById(itemId);
        if (after != null && after.getQuantity() <= 0) {
            playerItemMapper.deleteById(itemId);
        }
    }

    @Transactional
    public void discard(Integer userId, Integer itemId, Integer quantity) {
        validateQuantity(quantity);
        PlayerItem item = playerItemMapper.selectById(itemId);
        if (item == null || !item.getUserId().equals(userId))
            throw new RuntimeException("道具不存在");
        if (item.getQuantity() < quantity)
            throw new RuntimeException("道具数量不足");

        if (playerItemMapper.reduceQuantity(itemId, quantity) == 0) {
            throw new RuntimeException("道具数量不足");
        }
        PlayerItem after = playerItemMapper.selectById(itemId);
        if (after != null && after.getQuantity() <= 0) {
            playerItemMapper.deleteById(itemId);
        }
    }

    @Transactional
    public PlayerItem equip(Integer userId, String itemType, String itemName,
                             String effectType, BigDecimal effectValue) {
        // 找空槽位
        Integer emptySlot = null;
        List<PlayerItem> items = playerItemMapper.findByUserId(userId);
        for (int i = 1; i <= 10; i++) {
            final int slot = i;
            if (items.stream().noneMatch(it -> it.getSlotIndex() == slot)) {
                emptySlot = i;
                break;
            }
        }
        if (emptySlot == null) throw new RuntimeException("道具背包已满(10格)，请先丢弃一些");

        PlayerItem item = new PlayerItem();
        item.setUserId(userId);
        item.setSlotIndex(emptySlot);
        item.setItemType(itemType);
        item.setItemName(itemName);
        item.setEffectType(effectType);
        item.setEffectValue(effectValue);
        item.setQuantity(1);
        item.setIsConsumable(0);
        playerItemMapper.insert(item);
        return item;
    }

    /** 纵深防御：负数会让 quantity = quantity - (-x) 越用越多。 */
    private void validateQuantity(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new RuntimeException("数量必须大于 0");
        }
        if (quantity > MAX_ITEM_QUANTITY) {
            throw new RuntimeException("单次数量不能超过 " + MAX_ITEM_QUANTITY);
        }
    }
}
