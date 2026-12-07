import type { Task } from '../types';

interface Props {
  task: Task;
  onDragStart: () => void;
  onDropBefore: () => void;
  onEdit: () => void;
  onDelete: () => void;
  onAdvance?: () => void;
}

const formatDate = (iso: string) =>
  new Date(`${iso}T00:00:00`).toLocaleDateString(undefined, { day: 'numeric', month: 'short' });

export default function TaskCard({ task, onDragStart, onDropBefore, onEdit, onDelete, onAdvance }: Props) {
  return (
    <article
      className={`task priority-${task.priority.toLowerCase()}`}
      draggable
      onDragStart={onDragStart}
      onDragOver={(e) => e.preventDefault()}
      onDrop={(e) => {
        e.stopPropagation();
        onDropBefore();
      }}
    >
      <div className="task-title">{task.title}</div>
      {task.description && <p className="task-desc">{task.description}</p>}
      <div className="task-meta">
        <span className={`badge priority`}>{task.priority.toLowerCase()}</span>
        {task.dueDate && (
          <span className={`badge${task.overdue ? ' overdue' : ''}`}>
            {task.overdue ? 'Overdue · ' : 'Due '}
            {formatDate(task.dueDate)}
          </span>
        )}
      </div>
      <div className="task-actions">
        {onAdvance && (
          <button onClick={onAdvance} aria-label={`Move ${task.title} forward`}>
            →
          </button>
        )}
        <button onClick={onEdit} aria-label={`Edit ${task.title}`}>
          Edit
        </button>
        <button onClick={onDelete} aria-label={`Delete ${task.title}`}>
          Delete
        </button>
      </div>
    </article>
  );
}
