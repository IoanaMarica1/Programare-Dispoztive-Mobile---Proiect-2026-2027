package com.wanderly.backend.controller;

import com.wanderly.backend.dto.common.PageResponse;
import com.wanderly.backend.dto.ranking.RankingEventResponse;
import com.wanderly.backend.service.RankingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users/ranking")
@RequiredArgsConstructor
public class RankingController {

    private final RankingService rankingService;

    /** The traveler's points history, newest first. */
    @GetMapping("/events")
    public PageResponse<RankingEventResponse> events(Authentication authentication,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "20") int size) {
        return rankingService.history(authentication.getName(),
                PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 50)));
    }
}
