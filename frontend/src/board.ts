import type { Task, TaskStatus } from './types';

/** Tasks of one column, in display order. */
export function column(tasks: Task[], status: TaskStatus): Task[] {
  return tasks.filter((t) => t.status === status).sort((a, b) => a.position - b.position);
}

/**
 * Applies a drag-and-drop move locally (mirrors the server rules) so the
 * board updates instantly, before the API call returns.
 */
export function applyMove(tasks: Task[], taskId: number, status: TaskStatus, position: number): Task[] {
  const moving = tasks.find((t) => t.id === taskId);
  if (!moving) return tasks;

  const from = moving.status;
  const source = column(tasks, from).filter((t) => t.id !== taskId);
  const target = from === status ? source : column(tasks, status);
  target.splice(Math.min(position, target.length), 0, { ...moving, status });

  const renumbered = new Map<number, Task>();
  target.forEach((t, i) => renumbered.set(t.id, { ...t, status, position: i }));
  if (from !== status) source.forEach((t, i) => renumbered.set(t.id, { ...t, position: i }));

  return tasks.map((t) => renumbered.get(t.id) ?? t);
}
