package tech.lime.eth.repositories;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;
import tech.lime.eth.models.Transaction;

@Repository
public interface TransactionRepository extends CrudRepository<Transaction, String> {
}
