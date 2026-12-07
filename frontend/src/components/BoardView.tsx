import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { api } from '../api/client';
import { applyMove, column } from '../board';
import { COLUMNS, type Board, type BoardStats, type Priority, type Task, type TaskStatus } from '../types';
import TaskCard from './TaskCard';
import TaskEditor from './TaskEditor';

interface Props {
  board: Board;
  onDelete: () => void;
}

export default function BoardView({ board, onDelete }: Props) {
  const [tasks, setTasks] = useState<Task[]>([]);
  const [stats, setStats] = useState<BoardStats | null>(null);
  const [query, setQuery] = useState('');
  const [title, setTitle] = useState('');
  const [priority, setPriority] = useState<Priority>('MEDIUM');
  const [dueDate, setDueDate] = useState('');
  const [editing, setEditing] = useState<Task | null>(null);
  const [dragId, setDragId] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    try {
      const [list, s] = await Promise.all([api.tasks(board.id, query), api.stats(board.id)]);
      setTasks(list);
      setStats(s);
    } catch (err) {
      setError((err as Error).message);
    }
  }, [board.id, query]);

  useEffect(() => {
    const timer = setTimeout(load, 250); // debounce typing in the search box
    return () => clearTimeout(timer);
  }, [load]);

  async function addTask(e: FormEvent) {
    e.preventDefault();
    if (!title.trim()) return;
    try {
      await api.addTask(board.id, { title: title.trim(), priority, dueDate: dueDate || null });
      setTitle('');
      setDueDate('');
      load();
    } catch (err) {
      setError((err as Error).message);
    }
  }

  async function move(taskId: number, status: TaskStatus, position: number) {
    const before = tasks;
    setTasks(applyMove(tasks, taskId, status, position)); // optimistic update
    try {
      await api.moveTask(taskId, status, position);
      load();
    } catch (err) {
      setTasks(before); // roll back if the server refused
      setError((err as Error).message);
    }
  }

  async function remove(task: Task) {
    await api.deleteTask(task.id);
    load();
  }

  function dropOnColumn(status: TaskStatus, index: number) {
    if (dragId !== null) move(dragId, status, index);
    setDragId(null);
  }

  return (
    <section className="board">
      <header className="board-header">
        <div>
          <h2>{board.name}</h2>
          {stats && (
            <div className="stats" aria-label="Board progress">
              <div className="progress">
                <div className="progress-bar" style={{ width: `${stats.percentDone}%` }} />
              </div>
              <span>{stats.percentDone}% done</span>
              {stats.overdue > 0 && <span className="badge overdue">{stats.overdue} overdue</span>}
            </div>
          )}
        </div>
        <div className="board-actions">
          <input
            type="search"
            placeholder="Search tasks"
            aria-label="Search tasks"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          <button className="danger" onClick={onDelete}>
            Delete board
          </button>
        </div>
      </header>

      <form className="add-task" onSubmit={addTask}>
        <input aria-label="Task title" placeholder="What needs doing?" value={title} onChange={(e) => setTitle(e.target.value)} />
        <select aria-label="Priority" value={priority} onChange={(e) => setPriority(e.target.value as Priority)}>
          <option value="LOW">Low</option>
          <option value="MEDIUM">Medium</option>
          <option value="HIGH">High</option>
        </select>
        <input type="date" aria-label="Due date" value={dueDate} onChange={(e) => setDueDate(e.target.value)} />
        <button type="submit" className="primary">Add task</button>
      </form>

      {error && <p role="alert" className="error">{error}</p>}

      <div className="columns">
        {COLUMNS.map(({ status, title: heading }) => {
          const cards = column(tasks, status);
          return (
            <div
              key={status}
              className="column"
              data-testid={`column-${status}`}
              onDragOver={(e) => e.preventDefault()}
              onDrop={() => dropOnColumn(status, cards.length)}
            >
              <h3>
                {heading} <span className="count">{cards.length}</span>
              </h3>
              {cards.map((task, index) => (
                <TaskCard
                  key={task.id}
                  task={task}
                  onDragStart={() => setDragId(task.id)}
                  onDropBefore={() => dropOnColumn(status, index)}
                  onEdit={() => setEditing(task)}
                  onDelete={() => remove(task)}
                  onAdvance={
                    status !== 'DONE'
                      ? () => move(task.id, status === 'TODO' ? 'IN_PROGRESS' : 'DONE', 0)
                      : undefined
                  }
                />
              ))}
            </div>
          );
        })}
      </div>

      {editing && (
        <TaskEditor
          task={editing}
          onCancel={() => setEditing(null)}
          onSave={async (input) => {
            await api.editTask(editing.id, input);
            setEditing(null);
            load();
          }}
        />
      )}
    </section>
  );
}
