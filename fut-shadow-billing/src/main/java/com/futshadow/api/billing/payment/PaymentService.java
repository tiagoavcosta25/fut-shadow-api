package com.futshadow.api.billing.payment;

import com.futshadow.api.shared.exception.ResourceNotFoundException;
import com.futshadow.api.licensing.template.LicenseTemplate;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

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
            final LicenseTemplate template
    ) {
        return paymentRepository.save(
                new Payment(userUid, "paddle", template)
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
