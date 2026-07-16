package cl.gamehost.service;

import cl.gamehost.exception.ResourceNotFoundException;
import cl.gamehost.model.dto.PaymentDTO;
import cl.gamehost.model.entity.Payment;
import cl.gamehost.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;

    private static final Set<String> VALID_METHODS = Set.of(
            "DEBIT_SIMULATED",
            "CREDIT_SIMULATED",
            "ERROR_SIMULATED"
    );

    private static final Set<String> VALID_STATUSES = Set.of(
            "PENDING",
            "APPROVED",
            "REJECTED",
            "CANCELLED"
    );

    public List<PaymentDTO> findAll() {
        return paymentRepository.findAll()
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public PaymentDTO findById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado con id: " + id));

        return toDTO(payment);
    }

    public List<PaymentDTO> findByServerId(Long serverId) {
        return paymentRepository.findByServerId(serverId)
                .stream()
                .map(this::toDTO)
                .toList();
    }

    public PaymentDTO create(PaymentDTO paymentDTO) {
        String method = normalizeMethod(paymentDTO.getPaymentMethod());

        paymentRepository.findFirstByServerIdAndStatus(paymentDTO.getServerId(), "APPROVED")
                .ifPresent(payment -> {
                    throw new IllegalArgumentException("El servidor ya tiene un pago aprobado");
                });

        Payment payment = toEntity(paymentDTO);
        payment.setPaymentMethod(method);
        payment.setStatus(resolveStatusByMethod(method));

        Payment savedPayment = paymentRepository.save(payment);

        log.info("Pago creado con id {} para servidor {}", savedPayment.getId(), savedPayment.getServerId());

        return toDTO(savedPayment);
    }

    public PaymentDTO updateStatus(Long id, String status) {
        String normalizedStatus = normalizeStatus(status);

        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado con id: " + id));

        payment.setStatus(normalizedStatus);

        return toDTO(paymentRepository.save(payment));
    }

    public PaymentDTO cancel(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pago no encontrado con id: " + id
                ));

        if ("APPROVED".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException(
                    "No se puede cancelar un pago aprobado"
            );
        }

        if ("CANCELLED".equalsIgnoreCase(payment.getStatus())) {
            throw new IllegalArgumentException(
                    "El pago ya se encuentra cancelado"
            );
        }

        payment.setStatus("CANCELLED");

        return toDTO(paymentRepository.save(payment));
    }

    private String resolveStatusByMethod(String method) {
        if ("ERROR_SIMULATED".equals(method)) {
            return "REJECTED";
        }

        return "APPROVED";
    }

    private String normalizeMethod(String method) {
        String normalized = method.trim().toUpperCase();

        if (!VALID_METHODS.contains(normalized)) {
            throw new IllegalArgumentException("Método de pago inválido. Use DEBIT_SIMULATED, CREDIT_SIMULATED o ERROR_SIMULATED");
        }

        return normalized;
    }

    private String normalizeStatus(String status) {
        String normalized = status.trim().toUpperCase();

        if (!VALID_STATUSES.contains(normalized)) {
            throw new IllegalArgumentException("Estado inválido. Use PENDING, APPROVED, REJECTED o CANCELLED");
        }

        return normalized;
    }

    private PaymentDTO toDTO(Payment payment) {
        return new PaymentDTO(
                payment.getId(),
                payment.getServerId(),
                payment.getAmount(),
                payment.getPaymentMethod(),
                payment.getStatus(),
                payment.getCreatedAt()
        );
    }

    private Payment toEntity(PaymentDTO paymentDTO) {
        Payment payment = new Payment();

        payment.setServerId(paymentDTO.getServerId());
        payment.setAmount(paymentDTO.getAmount());
        payment.setPaymentMethod(paymentDTO.getPaymentMethod());
        payment.setStatus(paymentDTO.getStatus());

        return payment;
    }
}