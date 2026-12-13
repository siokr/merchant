package com.sim.merchant.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("player_event_chain_progress")
public class PlayerEventChainProgress {
    @TableId(type = IdType.AUTO)
    private Integer id;
    private Integer userId;
    @TableField("chain_key")
    private String chainKey;
    private Integer currentStage;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
