package com.sim.merchant.controller;

import com.sim.merchant.service.PartnerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 伙伴管理。
 *
 * <p>整改前这里还有 {@code POST /hire} 与 {@code POST /replace}：
 * 伙伴类型、名称、效果类型、效果数值全部取自请求体，服务端不查表也不设上限 ——
 * 客户端传 {@code effectValue: 999999} 就能免费获得无限强度伙伴（ROADMAP T1.3）。
 * 这两个接口在前端从未被调用（伙伴只能通过旅行事件或酒馆雇佣获得），
 * 因此直接删除；数值现在只由服务端的事件池/酒馆池决定。</p>
 */
@RestController
@RequestMapping("/api/partner")
@RequiredArgsConstructor
public class PartnerController {

    private final PartnerService partnerService;

    @GetMapping
    public Result getPartners(@RequestAttribute Integer userId) {
        return Result.success(partnerService.getPartners(userId));
    }

    @PostMapping("/dismiss")
    public Result dismiss(@RequestAttribute Integer userId,
                          @RequestBody java.util.Map<String, Integer> body) {
        try {
            partnerService.dismiss(userId, body.get("partnerId"));
            return Result.success("解雇成功");
        } catch (RuntimeException e) {
            return Result.fail(e.getMessage());
        }
    }
}
