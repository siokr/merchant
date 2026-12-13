package com.sim.merchant.controller;

import com.sim.merchant.service.PartnerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@RestController
@RequestMapping("/api/partner")
@RequiredArgsConstructor
public class PartnerController {

    private final PartnerService partnerService;

    @GetMapping
    public Result getPartners(@RequestAttribute Integer userId) {
        return Result.success(partnerService.getPartners(userId));
    }

    @PostMapping("/hire")
    public Result hire(@RequestAttribute Integer userId,
                       @RequestBody Map<String, Object> body) {
        return Result.success(partnerService.hire(
            userId,
            (String) body.get("partnerType"),
            (String) body.get("partnerName"),
            (String) body.get("effectType"),
            new BigDecimal(body.get("effectValue").toString())
        ));
    }

    @PostMapping("/replace")
    public Result replace(@RequestAttribute Integer userId,
                          @RequestBody Map<String, Object> body) {
        return Result.success(partnerService.replace(
            userId,
            (Integer) body.get("slotIndex"),
            (String) body.get("partnerType"),
            (String) body.get("partnerName"),
            (String) body.get("effectType"),
            new BigDecimal(body.get("effectValue").toString())
        ));
    }

    @PostMapping("/dismiss")
    public Result dismiss(@RequestAttribute Integer userId,
                          @RequestBody Map<String, Integer> body) {
        partnerService.dismiss(userId, body.get("partnerId"));
        return Result.success("解雇成功");
    }
}
