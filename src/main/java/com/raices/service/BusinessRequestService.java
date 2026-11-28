package com.raices.service;

import com.raices.dto.BusinessRequestResultDto;
import com.raices.dto.CreateBusinessRequest;
import com.raices.entity.BusinessRequest;
import com.raices.entity.BusinessRequestStatus;
import com.raices.exception.ApiException;
import com.raices.repository.BusinessRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BusinessRequestService {

    private final BusinessRequestRepository businessRequestRepository;
    private final CatalogService catalogService;

    public BusinessRequestService(
            BusinessRequestRepository businessRequestRepository,
            CatalogService catalogService) {
        this.businessRequestRepository = businessRequestRepository;
        this.catalogService = catalogService;
    }

    @Transactional
    public BusinessRequestResultDto createBusinessRequest(CreateBusinessRequest request) {
        if ((request.latitude() == null) != (request.longitude() == null)) {
            throw ApiException.badRequest("INVALID_COORDINATES",
                    "Las coordenadas deben enviarse juntas o ambas nulas");
        }

        catalogService.ensureCommunityExists(request.communityId());

        BusinessRequest entity = new BusinessRequest();
        entity.setCommunityId(request.communityId());
        entity.setName(request.name().trim());
        entity.setCategory(request.category());
        entity.setDescription(request.description().trim());
        entity.setContact(request.contact().trim());
        entity.setLatitude(request.latitude());
        entity.setLongitude(request.longitude());
        entity.setStatus(BusinessRequestStatus.PENDING);

        BusinessRequest saved = businessRequestRepository.save(entity);
        return new BusinessRequestResultDto(saved.getId(), saved.getStatus());
    }
}
