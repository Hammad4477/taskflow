import { applyMove, column } from '../board';
import type { Task, TaskStatus } from '../types';

const task = (id: number, status: TaskStatus, position: number): Task => ({
  id, title: `T${id}`, description: null, status, priority: 'MEDIUM',
  dueDate: null, position, overdue: false, updatedAt: '',
});

const titles = (tasks: Task[], status: TaskStatus) => column(tasks, status).map((t) => t.title);

describe('applyMove', () => {
  const board = [task(1, 'TODO', 0), task(2, 'TODO', 1), task(3, 'TODO', 2), task(4, 'DONE', 0)];

  it('reorders inside a column', () => {
    expect(titles(applyMove(board, 3, 'TODO', 0), 'TODO')).toEqual(['T3', 'T1', 'T2']);
  });

  it('moves across columns and closes the gap', () => {
    const result = applyMove(board, 2, 'DONE', 0);
    expect(titles(result, 'TODO')).toEqual(['T1', 'T3']);
    expect(titles(result, 'DONE')).toEqual(['T2', 'T4']);
    expect(column(result, 'TODO').map((t) => t.position)).toEqual([0, 1]);
  });

  it('clamps a position past the end', () => {
    expect(titles(applyMove(board, 1, 'IN_PROGRESS', 99), 'IN_PROGRESS')).toEqual(['T1']);
  });

  it('ignores unknown tasks', () => {
    expect(applyMove(board, 42, 'DONE', 0)).toBe(board);
  });
});
