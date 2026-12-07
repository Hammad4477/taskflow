package io.github.hammad4477.taskflow.board;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class TaskTest {

    private final Board board = new Board(1L, "Work");
    private final LocalDate today = LocalDate.of(2026, 12, 8);

    @Test
    void defaultsToMediumPriorityInTodo() {
        Task task = new Task(board, "Write README", null, null, null, 0);

        assertThat(task.getPriority()).isEqualTo(Priority.MEDIUM);
        assertThat(task.getStatus()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void overdueOnlyWhenPastDueAndNotDone() {
        Task task = new Task(board, "Pay bills", null, Priority.HIGH, today.minusDays(1), 0);
        assertThat(task.isOverdue(today)).isTrue();

        task.placeAt(TaskStatus.DONE, 0);
        assertThat(task.isOverdue(today)).isFalse();

        Task dueToday = new Task(board, "Call", null, Priority.LOW, today, 0);
        assertThat(dueToday.isOverdue(today)).isFalse();
    }

    @Test
    void editKeepsPriorityWhenNoneGiven() {
        Task task = new Task(board, "Old", null, Priority.HIGH, null, 0);
        task.edit("New", "details", null, null);

        assertThat(task.getTitle()).isEqualTo("New");
        assertThat(task.getPriority()).isEqualTo(Priority.HIGH);
    }
}
