package org.example.returns.service;

import org.example.returns.dto.ReturnCreateRequest;
import org.example.returns.dto.ReturnDecisionRequest;
import org.example.returns.dto.ReturnResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.example.user.entity.User;

public interface ReturnService {
    ReturnResponse create(User user, ReturnCreateRequest request);
    Page<ReturnResponse> getMine(User user, Pageable pageable);
    Page<ReturnResponse> getAll(Pageable pageable);
    ReturnResponse decide(User actor, Long id, boolean approve, ReturnDecisionRequest request);
    ReturnResponse markRefundPaid(User actor, Long id, ReturnDecisionRequest request);
}
