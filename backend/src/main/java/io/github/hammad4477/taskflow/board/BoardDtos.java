package io.github.hammad4477.taskflow.board;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

public final class BoardDtos {

    private BoardDtos() {
    }

    public record BoardRequest(@NotBlank @Size(max = 80) String name) {
    }

    public record BoardResponse(Long id, String name, Instant createdAt) {

        static BoardResponse from(Board b) {
            return new BoardResponse(b.getId(), b.getName(), b.getCreatedAt());
        }
    }

    public record TaskRequest(
            @NotBlank @Size(max = 120) String title,
            @Size(max = 2000) String description,
            Priority priority,
            LocalDate dueDate) {
    }

    public record MoveRequest(@NotNull TaskStatus status, @Min(0) int position) {
    }

    public record TaskResponse(Long id, String title, String description, TaskStatus status, Priority priority,
                               LocalDate dueDate, int position, boolean overdue, Instant updatedAt) {

        static TaskResponse from(Task t, LocalDate today) {
            return new TaskResponse(t.getId(), t.getTitle(), t.getDescription(), t.getStatus(), t.getPriority(),
                    t.getDueDate(), t.getPosition(), t.isOverdue(today), t.getUpdatedAt());
        }
    }

    public record BoardStats(Map<TaskStatus, Integer> countByStatus, long overdue, int percentDone) {
    }
}
