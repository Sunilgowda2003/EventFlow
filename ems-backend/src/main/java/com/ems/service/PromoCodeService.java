package com.ems.service;

import com.ems.entity.PromoCode;
import com.ems.exception.BadRequestException;
import com.ems.repository.PromoCodeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PromoCodeService {

    private final PromoCodeRepository promoCodeRepository;

    public PromoCode validatePromo(String rawCode) {
        PromoCode promo = promoCodeRepository.findByCodeIgnoreCase(rawCode.trim())
                .orElseThrow(() -> new BadRequestException("Invalid promo code"));

        if (!Boolean.TRUE.equals(promo.getActive()) || promo.getExpiryDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("Promo code has expired or is inactive");
        }
        if (promo.getUsedCount() >= promo.getMaxUses()) {
            throw new BadRequestException("Promo code redemption limit reached");
        }
        return promo;
    }

    @Transactional
    public PromoCode createPromo(PromoCode req) {
        if (promoCodeRepository.findByCodeIgnoreCase(req.getCode().trim()).isPresent()) {
            throw new BadRequestException("Promo code already exists");
        }
        req.setCode(req.getCode().trim().toUpperCase());
        req.setUsedCount(0);
        req.setActive(true);
        return promoCodeRepository.save(req);
    }

    public List<PromoCode> getAllPromos() {
        return promoCodeRepository.findAll();
    }
}