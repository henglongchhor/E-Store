package org.example.returns.service;

import org.example.returns.dto.ReturnCreateRequest;
import org.example.returns.dto.ReturnDecisionRequest;
import org.example.returns.dto.ReturnResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ReturnService {
    ReturnResponse create(String email, ReturnCreateRequest request);
    Page<ReturnResponse> getMine(String email, Pageable pageable);
    Page<ReturnResponse> getAll(Pageable pageable);
    ReturnResponse decide(String actor, Long id, boolean approve, ReturnDecisionRequest request);
    ReturnResponse markRefundPaid(String actor, Long id, ReturnDecisionRequest request);
}
