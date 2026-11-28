package com.raices.service;

import com.raices.config.TokenHasher;
import com.raices.dto.TouristSessionDto;
import com.raices.entity.Tourist;
import com.raices.repository.TouristRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TouristSessionService {

    private final TouristRepository touristRepository;

    public TouristSessionService(TouristRepository touristRepository) {
        this.touristRepository = touristRepository;
    }

    @Transactional
    public TouristSessionDto createSession() {
        String rawToken = TokenHasher.generateToken();
        Tourist tourist = new Tourist();
        tourist.setSessionTokenHash(TokenHasher.sha256Hex(rawToken));
        Tourist saved = touristRepository.save(tourist);
        return new TouristSessionDto(saved.getId(), rawToken);
    }
}
