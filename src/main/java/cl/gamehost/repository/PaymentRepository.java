package cl.gamehost.repository;

import cl.gamehost.model.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    List<Payment> findByServerId(Long serverId);

    Optional<Payment> findFirstByServerIdAndStatus(Long serverId, String status);
}