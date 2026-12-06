package org.example.repository;

import org.example.model.ChangeLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ChangeLogRepo extends JpaRepository<ChangeLog, Long> {
}
