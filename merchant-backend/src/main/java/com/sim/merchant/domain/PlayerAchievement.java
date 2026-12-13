package com.sim.merchant.domain;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PlayerAchievement {
    private Integer id;
    private Integer userId;
    private Integer achieveId;
    private Integer progress;
    private Integer completed;
    private LocalDateTime completedAt;
}
