package io.github.hammad4477.taskflow.board;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BoardRepository extends JpaRepository<Board, Long> {

    List<Board> findByOwnerIdOrderByCreatedAtAsc(Long ownerId);

    Optional<Board> findByIdAndOwnerId(Long id, Long ownerId);
}
