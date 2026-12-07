package io.github.hammad4477.taskflow.board;

import io.github.hammad4477.taskflow.board.BoardDtos.BoardResponse;
import io.github.hammad4477.taskflow.board.BoardDtos.BoardStats;
import io.github.hammad4477.taskflow.board.BoardDtos.MoveRequest;
import io.github.hammad4477.taskflow.board.BoardDtos.TaskRequest;
import io.github.hammad4477.taskflow.board.BoardDtos.TaskResponse;
import io.github.hammad4477.taskflow.common.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Boards and their tasks. Every lookup is scoped to the caller, and another
 * user's board answers 404 (not 403) so its existence is not revealed.
 */
@Service
public class BoardService {

    private final BoardRepository boards;
    private final TaskRepository tasks;
    private final Clock clock;

    public BoardService(BoardRepository boards, TaskRepository tasks, Clock clock) {
        this.boards = boards;
        this.tasks = tasks;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<BoardResponse> listBoards(Long userId) {
        return boards.findByOwnerIdOrderByCreatedAtAsc(userId).stream().map(BoardResponse::from).toList();
    }

    @Transactional
    public BoardResponse createBoard(Long userId, String name) {
        return BoardResponse.from(boards.save(new Board(userId, name.trim())));
    }

    @Transactional
    public BoardResponse renameBoard(Long userId, Long boardId, String name) {
        Board board = ownedBoard(userId, boardId);
        board.rename(name.trim());
        return BoardResponse.from(board);
    }

    @Transactional
    public void deleteBoard(Long userId, Long boardId) {
        Board board = ownedBoard(userId, boardId);
        tasks.deleteByBoardId(board.getId());
        boards.delete(board);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> listTasks(Long userId, Long boardId, String search) {
        ownedBoard(userId, boardId);
        List<Task> found = search == null || search.isBlank()
                ? tasks.findByBoardIdOrderByStatusAscPositionAsc(boardId)
                : tasks.search(boardId, search.trim());
        LocalDate today = LocalDate.now(clock);
        return found.stream().map(t -> TaskResponse.from(t, today)).toList();
    }

    /** New tasks go to the bottom of the To Do column. */
    @Transactional
    public TaskResponse addTask(Long userId, Long boardId, TaskRequest request) {
        Board board = ownedBoard(userId, boardId);
        int position = tasks.countByBoardIdAndStatus(boardId, TaskStatus.TODO);
        Task task = tasks.save(new Task(board, request.title().trim(), request.description(),
                request.priority(), request.dueDate(), position));
        return TaskResponse.from(task, LocalDate.now(clock));
    }

    @Transactional
    public TaskResponse editTask(Long userId, Long taskId, TaskRequest request) {
        Task task = ownedTask(userId, taskId);
        task.edit(request.title().trim(), request.description(), request.priority(), request.dueDate());
        return TaskResponse.from(task, LocalDate.now(clock));
    }

    /**
     * Moves a card to a column and position (drag and drop). Both the source
     * and the target column are renumbered 0..n-1 so positions never have gaps
     * or duplicates.
     */
    @Transactional
    public TaskResponse moveTask(Long userId, Long taskId, MoveRequest move) {
        Task task = ownedTask(userId, taskId);
        Long boardId = task.getBoard().getId();
        TaskStatus from = task.getStatus();

        List<Task> source = new ArrayList<>(tasks.findByBoardIdAndStatusOrderByPositionAsc(boardId, from));
        source.removeIf(t -> t.getId().equals(task.getId()));
        List<Task> target = from == move.status()
                ? source
                : new ArrayList<>(tasks.findByBoardIdAndStatusOrderByPositionAsc(boardId, move.status()));

        target.add(Math.min(move.position(), target.size()), task);
        renumber(target, move.status());
        if (target != source) {
            renumber(source, from);
        }
        return TaskResponse.from(task, LocalDate.now(clock));
    }

    @Transactional
    public void deleteTask(Long userId, Long taskId) {
        Task task = ownedTask(userId, taskId);
        TaskStatus status = task.getStatus();
        Long boardId = task.getBoard().getId();
        tasks.delete(task);
        tasks.flush();
        renumber(tasks.findByBoardIdAndStatusOrderByPositionAsc(boardId, status), status);
    }

    @Transactional(readOnly = true)
    public BoardStats stats(Long userId, Long boardId) {
        ownedBoard(userId, boardId);
        List<Task> all = tasks.findByBoardIdOrderByStatusAscPositionAsc(boardId);
        Map<TaskStatus, Integer> counts = new EnumMap<>(TaskStatus.class);
        for (TaskStatus s : TaskStatus.values()) {
            counts.put(s, 0);
        }
        all.forEach(t -> counts.merge(t.getStatus(), 1, Integer::sum));
        LocalDate today = LocalDate.now(clock);
        long overdue = all.stream().filter(t -> t.isOverdue(today)).count();
        int percentDone = all.isEmpty() ? 0 : Math.round(100f * counts.get(TaskStatus.DONE) / all.size());
        return new BoardStats(counts, overdue, percentDone);
    }

    private static void renumber(List<Task> column, TaskStatus status) {
        for (int i = 0; i < column.size(); i++) {
            column.get(i).placeAt(status, i);
        }
    }

    private Board ownedBoard(Long userId, Long boardId) {
        return boards.findByIdAndOwnerId(boardId, userId)
                .orElseThrow(() -> new NotFoundException("Board " + boardId + " was not found"));
    }

    private Task ownedTask(Long userId, Long taskId) {
        return tasks.findOwned(taskId, userId)
                .orElseThrow(() -> new NotFoundException("Task " + taskId + " was not found"));
    }
}
