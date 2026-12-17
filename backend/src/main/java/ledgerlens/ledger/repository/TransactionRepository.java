package ledgerlens.ledger.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ledgerlens.ledger.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction,Long>{
    Optional<Transaction>findByTransactionReference(String transactionReference);
    List<Transaction>findAllByOrderByCreatedAtDesc();
    boolean existsByReversalOf_Id(Long originalTransactionId);
}
