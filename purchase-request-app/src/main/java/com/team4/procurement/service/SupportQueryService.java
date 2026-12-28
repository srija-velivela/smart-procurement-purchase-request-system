
package com.team4.procurement.service;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.team4.procurement.dto.SupportQueryRequest;
import com.team4.procurement.dto.SupportQueryResponse;
import com.team4.procurement.dto.SupportQueryResponseRequest;
import com.team4.procurement.entity.SupportQuery;
import com.team4.procurement.entity.User;
import com.team4.procurement.repository.SupportQueryRepository;
import com.team4.procurement.repository.UserRepository;

@Service
public class SupportQueryService {

    private final SupportQueryRepository queryRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    public SupportQueryService(
            SupportQueryRepository queryRepository,
            UserRepository userRepository,NotificationService notificationService) {
        this.queryRepository = queryRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public SupportQueryResponse submitQuery(
            SupportQueryRequest request,
            Authentication authentication) {

        User user = getLoggedInUser(authentication);

        SupportQuery query = new SupportQuery();
        query.setUser(user);
        query.setSubject(request.subject().trim());
        query.setCategory(request.category().trim());
        query.setDescription(request.description().trim());
        query.setStatus("OPEN");

        SupportQuery savedQuery = queryRepository.save(query);

        notificationService.notifyAllAdmins(
                "New help query",
                user.getFullName() + " submitted a help query: " +
                        savedQuery.getSubject(),
                "SUPPORT",
                "HELP",
                savedQuery.getQueryId()
        );

        return toResponse(savedQuery);
    }

    @Transactional(readOnly = true)
    public List<SupportQueryResponse> getQueries(
            Authentication authentication) {

        User user = getLoggedInUser(authentication);

        boolean isAdmin = authentication.getAuthorities().stream()
            .anyMatch(authority ->
                authority.getAuthority().equals("ROLE_ADMIN"));

        List<SupportQuery> queries = isAdmin
            ? queryRepository.findAllByOrderByCreatedAtDesc()
            : queryRepository.findByUser_UserIdOrderByCreatedAtDesc(
                user.getUserId());

        return queries.stream()
            .map(this::toResponse)
            .toList();
    }

    public SupportQueryResponse updateQueryResponse(
            Long queryId,
            SupportQueryResponseRequest request) {

        SupportQuery query = queryRepository.findById(queryId)
            .orElseThrow(() ->
                new RuntimeException("Support query not found"));

        query.setAdminResponse(request.adminResponse().trim());
        query.setStatus(request.status());

        SupportQuery savedQuery = queryRepository.save(query);

        notificationService.notifyEmail(
                savedQuery.getUser().getEmail(),
                "Help query response received",
                "Admin has responded to your help query: " +
                        savedQuery.getSubject(),
                "SUPPORT",
                "HELP",
                savedQuery.getQueryId()
        );

        return toResponse(savedQuery);
    }

    private User getLoggedInUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
            .orElseThrow(() ->
                new RuntimeException("Logged-in user not found"));
    }

    private SupportQueryResponse toResponse(SupportQuery query) {
        User user = query.getUser();

        return new SupportQueryResponse(
            query.getQueryId(),
            user.getUserId(),
            user.getFullName(),
            user.getEmail(),
            query.getSubject(),
            query.getCategory(),
            query.getDescription(),
            query.getStatus(),
            query.getAdminResponse(),
            query.getCreatedAt(),
            query.getUpdatedAt()
        );
    }
}
