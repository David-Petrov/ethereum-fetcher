package tech.lime.eth.repositories;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tech.lime.eth.models.Transaction;

@Repository
@Transactional
public interface TransactionRepository extends CrudRepository<Transaction, String> {
}
