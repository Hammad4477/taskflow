package io.github.hammad4477.taskflow.board;

import io.github.hammad4477.taskflow.auth.CurrentUser;
import io.github.hammad4477.taskflow.board.BoardDtos.BoardRequest;
import io.github.hammad4477.taskflow.board.BoardDtos.BoardResponse;
import io.github.hammad4477.taskflow.board.BoardDtos.BoardStats;
import io.github.hammad4477.taskflow.board.BoardDtos.MoveRequest;
import io.github.hammad4477.taskflow.board.BoardDtos.TaskRequest;
import io.github.hammad4477.taskflow.board.BoardDtos.TaskResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class BoardController {

    private final BoardService service;

    public BoardController(BoardService service) {
        this.service = service;
    }

    private static Long uid(Authentication auth) {
        return CurrentUser.from(auth).id();
    }

    @GetMapping("/boards")
    public List<BoardResponse> boards(Authentication auth) {
        return service.listBoards(uid(auth));
    }

    @PostMapping("/boards")
    @ResponseStatus(HttpStatus.CREATED)
    public BoardResponse createBoard(@Valid @RequestBody BoardRequest request, Authentication auth) {
        return service.createBoard(uid(auth), request.name());
    }

    @PutMapping("/boards/{boardId}")
    public BoardResponse renameBoard(@PathVariable Long boardId, @Valid @RequestBody BoardRequest request, Authentication auth) {
        return service.renameBoard(uid(auth), boardId, request.name());
    }

    @DeleteMapping("/boards/{boardId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBoard(@PathVariable Long boardId, Authentication auth) {
        service.deleteBoard(uid(auth), boardId);
    }

    @GetMapping("/boards/{boardId}/tasks")
    public List<TaskResponse> tasks(@PathVariable Long boardId, @RequestParam(required = false) String q, Authentication auth) {
        return service.listTasks(uid(auth), boardId, q);
    }

    @GetMapping("/boards/{boardId}/stats")
    public BoardStats stats(@PathVariable Long boardId, Authentication auth) {
        return service.stats(uid(auth), boardId);
    }

    @PostMapping("/boards/{boardId}/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse addTask(@PathVariable Long boardId, @Valid @RequestBody TaskRequest request, Authentication auth) {
        return service.addTask(uid(auth), boardId, request);
    }

    @PutMapping("/tasks/{taskId}")
    public TaskResponse editTask(@PathVariable Long taskId, @Valid @RequestBody TaskRequest request, Authentication auth) {
        return service.editTask(uid(auth), taskId, request);
    }

    @PatchMapping("/tasks/{taskId}/move")
    public TaskResponse moveTask(@PathVariable Long taskId, @Valid @RequestBody MoveRequest request, Authentication auth) {
        return service.moveTask(uid(auth), taskId, request);
    }

    @DeleteMapping("/tasks/{taskId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTask(@PathVariable Long taskId, Authentication auth) {
        service.deleteTask(uid(auth), taskId);
    }
}
