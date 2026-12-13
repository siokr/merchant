package com.sim.merchant.controller;

/**
 * @deprecated 已由 ShopController / TravelController / PartnerController / ItemController 替代。
 *             所有旧接口不再维护，新功能请使用新 Controller。
 *             rest 方法已迁移至 TravelController。
 */
@Deprecated
@org.springframework.web.bind.annotation.RestController
@org.springframework.web.bind.annotation.RequestMapping("/api/game/legacy")
public class GameController {

    // 此文件仅保留作为历史参考，所有功能已迁移至新 Controller。
    // 如需回滚，请从 git 历史中恢复。

}
