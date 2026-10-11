package com.futshadow.api.billing.payment;

import com.futshadow.api.licensing.api.LicenseTemplateRef;
import com.futshadow.api.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentService(final PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Payment createPending(
            final UUID userUid,
            final LicenseTemplateRef templateRef
    ) {
        return paymentRepository.save(
                new Payment(userUid, "paddle", templateRef.uid())
        );
    }

    @Transactional
    public void assignExternalTransactionId(
            final UUID paymentUid,
            final String transactionId
    ) {
        final Payment payment = paymentRepository.findById(paymentUid)
                .orElseThrow(ResourceNotFoundException::new);

        payment.assignExternalTransactionId(transactionId);
    }

    public Payment findByUid(final UUID paymentUid) {
        return paymentRepository
                .findById(paymentUid)
                .orElseThrow(ResourceNotFoundException::new);
    }
}
