package io.github.hammad4477.taskflow.board;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByBoardIdOrderByStatusAscPositionAsc(Long boardId);

    List<Task> findByBoardIdAndStatusOrderByPositionAsc(Long boardId, TaskStatus status);

    @Query("""
            select t from Task t
            where t.board.id = :boardId
              and (lower(t.title) like lower(concat('%', :text, '%'))
                   or lower(coalesce(t.description, '')) like lower(concat('%', :text, '%')))
            order by t.status, t.position""")
    List<Task> search(Long boardId, String text);

    @Query("select t from Task t join fetch t.board b where t.id = :id and b.ownerId = :ownerId")
    Optional<Task> findOwned(Long id, Long ownerId);

    int countByBoardIdAndStatus(Long boardId, TaskStatus status);

    void deleteByBoardId(Long boardId);
}
