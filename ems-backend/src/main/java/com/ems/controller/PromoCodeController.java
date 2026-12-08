package com.ems.controller;

import com.ems.entity.PromoCode;
import com.ems.service.PromoCodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/promos")
@RequiredArgsConstructor
public class PromoCodeController {

    private final PromoCodeService promoCodeService;

    @GetMapping("/validate")
    public ResponseEntity<?> validate(@RequestParam String code) {
        PromoCode promo = promoCodeService.validatePromo(code);
        return ResponseEntity.ok(Map.of(
                "code", promo.getCode(),
                "discountPercent", promo.getDiscountPercent()
        ));
    }

    @PostMapping
    public ResponseEntity<PromoCode> create(@RequestBody PromoCode promo) {
        return ResponseEntity.ok(promoCodeService.createPromo(promo));
    }

    @GetMapping
    public ResponseEntity<List<PromoCode>> listAll() {
        return ResponseEntity.ok(promoCodeService.getAllPromos());
    }
}