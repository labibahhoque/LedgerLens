
package ledgerlens.payment.repository;

import ledgerlens.payment.entity.Payment;
import ledgerlens.payment.entity.PaymentStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByUserIdAndIdempotencyKey(
            Long userId,
            String idempotencyKey);

    Optional<Payment> findByIdAndUserId(
            Long paymentId,
            Long userId);

    List<Payment> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    List<Payment> findAllByStatus(PaymentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Payment p WHERE p.id = :paymentId")
    Optional<Payment> findByIdForUpdate(
            @Param("paymentId") Long paymentId);
}
