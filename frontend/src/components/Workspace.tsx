import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { api } from '../api/client';
import type { Board, Session } from '../types';
import BoardView from './BoardView';

interface Props {
  session: Session;
  onSignOut: () => void;
}

export default function Workspace({ session, onSignOut }: Props) {
  const [boards, setBoards] = useState<Board[]>([]);
  const [activeId, setActiveId] = useState<number | null>(null);
  const [newName, setNewName] = useState('');
  const [error, setError] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    try {
      const list = await api.boards();
      setBoards(list);
      setActiveId((current) => (list.some((b) => b.id === current) ? current : list[0]?.id ?? null));
    } catch (err) {
      setError((err as Error).message);
    }
  }, []);

  useEffect(() => {
    refresh();
  }, [refresh]);

  async function createBoard(e: FormEvent) {
    e.preventDefault();
    if (!newName.trim()) return;
    const board = await api.createBoard(newName.trim());
    setNewName('');
    setBoards((b) => [...b, board]);
    setActiveId(board.id);
  }

  async function deleteBoard(id: number) {
    if (!window.confirm('Delete this board and all its tasks?')) return;
    await api.deleteBoard(id);
    refresh();
  }

  const active = boards.find((b) => b.id === activeId) ?? null;

  return (
    <div className="layout">
      <aside className="sidebar">
        <div className="brand">TaskFlow</div>
        <p className="muted small">Hi, {session.displayName}</p>
        <nav aria-label="Boards">
          {boards.map((b) => (
            <button
              key={b.id}
              className={`board-link${b.id === activeId ? ' active' : ''}`}
              onClick={() => setActiveId(b.id)}
            >
              {b.name}
            </button>
          ))}
        </nav>
        <form onSubmit={createBoard} className="new-board">
          <input
            aria-label="New board name"
            placeholder="New board"
            value={newName}
            onChange={(e) => setNewName(e.target.value)}
          />
          <button type="submit">Add</button>
        </form>
        <button className="link sign-out" onClick={onSignOut}>
          Sign out
        </button>
      </aside>

      <main className="content">
        {error && <p role="alert" className="error">{error}</p>}
        {active ? (
          <BoardView key={active.id} board={active} onDelete={() => deleteBoard(active.id)} />
        ) : (
          <div className="empty">
            <h2>No boards yet</h2>
            <p className="muted">Create your first board on the left to start adding tasks.</p>
          </div>
        )}
      </main>
    </div>
  );
}
